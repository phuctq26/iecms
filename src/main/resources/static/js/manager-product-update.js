document.addEventListener("DOMContentLoaded", function () {
    const wrappers = document.querySelectorAll(".searchable-select-wrapper");

    wrappers.forEach(wrapper => {
        const input = wrapper.querySelector(".searchable-select-input");
        const hidden = wrapper.querySelector("input[type='hidden']");
        const dropdown = wrapper.querySelector(".searchable-select-dropdown");
        const options = Array.from(wrapper.querySelectorAll(".searchable-select-option"));

        let selectedText = input.value;

        input.addEventListener("focus", function () {
            dropdown.classList.remove("d-none");
            filterOptions(this.value.trim());
        });

        document.addEventListener("click", function (e) {
            if (!wrapper.contains(e.target)) {
                dropdown.classList.add("d-none");
                if (!hidden.value) {
                    input.value = "";
                } else {
                    input.value = selectedText;
                }
            }
        });

        input.addEventListener("input", function () {
            const query = this.value.trim();
            filterOptions(query);

            if (query === "") {
                hidden.value = "";
                selectedText = "";
                options.forEach(o => o.classList.remove("is-selected"));
            }
        });

        options.forEach(opt => {
            opt.addEventListener("click", function () {
                const val = this.dataset.value;
                const text = this.textContent.trim();

                hidden.value = val;
                input.value = text;
                selectedText = text;

                options.forEach(o => o.classList.remove("is-selected"));
                this.classList.add("is-selected");

                dropdown.classList.add("d-none");
                input.classList.remove("is-invalid");

                const changeEvent = new Event("change", { bubbles: true });
                hidden.dispatchEvent(changeEvent);
            });
        });

        function filterOptions(query) {
            const cleanQuery = query.toLowerCase()
                .normalize("NFD").replace(/[\u0300-\u036f]/g, ""); // Remove accents
            let matchCount = 0;

            options.forEach(opt => {
                const optText = opt.textContent.toLowerCase()
                    .normalize("NFD").replace(/[\u0300-\u036f]/g, "");

                if (optText.includes(cleanQuery)) {
                    opt.classList.remove("d-none");
                    matchCount++;
                } else {
                    opt.classList.add("d-none");
                }
            });

            let noResultsMsg = wrapper.querySelector(".no-results-msg");
            if (matchCount === 0) {
                if (!noResultsMsg) {
                    noResultsMsg = document.createElement("div");
                    noResultsMsg.className = "searchable-select-option no-results-msg no-results";
                    noResultsMsg.textContent = "Không tìm thấy kết quả phù hợp.";
                    dropdown.appendChild(noResultsMsg);
                }
            } else {
                if (noResultsMsg) noResultsMsg.remove();
            }
        }
    });

    const productNameInput = document.getElementById("productName");
    const brandIdInput = document.getElementById("brandId");
    const seasonIdSelect = document.getElementById("seasonId");

    function cleanProductName(name) {
        if (!name) return "";
        let cleaned = name.replace(/[-_\/]/g, " ");
        return cleaned.replace(/\s+/g, " ").trim();
    }

    function checkDuplicateProduct() {
        if (!productNameInput || !brandIdInput || !seasonIdSelect) return;

        const rawName = productNameInput.value;
        const cleanedName = cleanProductName(rawName);
        productNameInput.value = cleanedName; // visually clean immediately

        const brandId = brandIdInput.value;
        const seasonId = seasonIdSelect.value;

        if (!cleanedName || !brandId || !seasonId) {
            return;
        }

        const formEl = document.querySelector("form");
        const actionAttr = formEl ? formEl.getAttribute("action") : "";
        const match = actionAttr.match(/\/manager\/products\/(\d+)\/update/);
        const productId = match ? match[1] : null;

        let checkUrl = `/manager/products/check-duplicate?name=${encodeURIComponent(cleanedName)}&brandId=${brandId}&seasonId=${seasonId}`;
        if (productId) {
            checkUrl += `&excludeId=${productId}`;
        }

        fetch(checkUrl)
            .then(response => response.json())
            .then(isDuplicate => {
                if (isDuplicate) {
                    const feedback = productNameInput.parentElement.querySelector(".invalid-feedback");
                    if (feedback) {
                        feedback.textContent = "Tên sản phẩm đã tồn tại trong tổ hợp Thương hiệu và Mùa này!";
                    }
                    productNameInput.classList.add("is-invalid");
                } else {
                    productNameInput.classList.remove("is-invalid");
                }
            })
            .catch(err => {
                console.error("Lỗi kiểm tra trùng lặp sản phẩm:", err);
            });
    }

    if (productNameInput) {
        productNameInput.addEventListener("blur", checkDuplicateProduct);
        productNameInput.addEventListener("input", function () {
            productNameInput.classList.remove("is-invalid");
        });
    }
    if (brandIdInput) {
        brandIdInput.addEventListener("change", checkDuplicateProduct);
    }
    if (seasonIdSelect) {
        seasonIdSelect.addEventListener("change", checkDuplicateProduct);
    }

    const form = document.querySelector("form");
    if (form) {
        form.addEventListener("submit", function (e) {
            if (productNameInput) {
                const cleaned = cleanProductName(productNameInput.value);
                productNameInput.value = cleaned;
            }

            let isValid = true;

            if (productNameInput && !productNameInput.value.trim()) {
                productNameInput.classList.add("is-invalid");
                const feedback = productNameInput.parentElement.querySelector(".invalid-feedback");
                if (feedback) feedback.textContent = "Vui lòng nhập tên sản phẩm.";
                isValid = false;
            }

            const requiredHiddens = form.querySelectorAll(".searchable-select-wrapper input[type='hidden'][required]");
            requiredHiddens.forEach(hidden => {
                if (!hidden.value) {
                    const wrapper = hidden.closest(".searchable-select-wrapper");
                    if (wrapper) {
                        const input = wrapper.querySelector(".searchable-select-input");
                        if (input) input.classList.add("is-invalid");
                    }
                    isValid = false;
                }
            });

            if (productNameInput && productNameInput.classList.contains("is-invalid")) {
                isValid = false;
            }

            if (!isValid) {
                e.preventDefault();
                e.stopPropagation();
            }
        });
    }

    const toasts = document.querySelectorAll(".toast-custom");
    toasts.forEach(toast => {
        setTimeout(() => {
            closeToast(toast.id);
        }, 5000);
    });
});

function closeToast(toastId) {
    const toast = document.getElementById(toastId);
    if (toast) {
        toast.style.transition = "opacity 0.3s ease, transform 0.3s ease";
        toast.style.opacity = "0";
        toast.style.transform = "translateX(100px)";
        setTimeout(() => {
            if (toast.parentNode) {
                toast.parentNode.removeChild(toast);
            }
        }, 300);
    }
}
