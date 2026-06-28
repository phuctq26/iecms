/* =============================================================
   IECMS WMS — Manager Inventory Check Create Script (manager-check-create.js)
   ============================================================= */

document.addEventListener("DOMContentLoaded", function () {
    const zoneHiddenInput = document.getElementById("zoneHiddenInput");
    const skuPreviewContainer = document.getElementById("skuPreviewContainer");
    const skuPreviewTbody = document.getElementById("skuPreviewTbody");
    const form = document.getElementById("checkCreateForm");

    if (zoneHiddenInput) {
        zoneHiddenInput.addEventListener("change", function () {
            const zoneId = this.value;

            if (!zoneId) {
                // Nếu không chọn zone, ẩn bảng và xóa dữ liệu cũ
                if (skuPreviewContainer) skuPreviewContainer.classList.add("d-none");
                if (skuPreviewTbody) skuPreviewTbody.innerHTML = "";
                return;
            }

            // Gọi API load danh sách các SKU thuộc zone này
            if (skuPreviewTbody) {
                skuPreviewTbody.innerHTML = `<tr><td colspan="3" class="text-center text-muted py-3"><i class="bi bi-arrow-clockwise animate-spin me-2"></i> Đang tải danh sách SKU...</td></tr>`;
            }
            if (skuPreviewContainer) skuPreviewContainer.classList.remove("d-none");

            fetch(`/manager/inventorycheck/get-skus-by-zone?zoneId=${zoneId}`)
                .then(response => {
                    if (!response.ok) {
                        throw new Error("Không thể tải thông tin SKU từ kệ kho");
                    }
                    return response.json();
                })
                .then(skus => {
                    if (skuPreviewTbody) {
                        skuPreviewTbody.innerHTML = "";
                        if (skus.length === 0) {
                            skuPreviewTbody.innerHTML = `<tr><td colspan="3" class="text-center text-danger fw-semibold py-3"><i class="bi bi-exclamation-circle me-1"></i> Không có SKU nào được gán trên kệ kho này!</td></tr>`;
                            return;
                        }

                        skus.forEach(sku => {
                            const tr = document.createElement("tr");
                            tr.innerHTML = `
                                <td class="fw-semibold text-primary">${sku.code}</td>
                                <td class="fw-500">${sku.name}</td>
                                <td class="text-end fw-bold text-success">${sku.systemQty}</td>
                            `;
                            skuPreviewTbody.appendChild(tr);
                        });
                    }
                })
                .catch(error => {
                    console.error("Lỗi khi tải SKU theo kệ kho:", error);
                    if (skuPreviewTbody) {
                        skuPreviewTbody.innerHTML = `<tr><td colspan="3" class="text-center text-danger py-3"><i class="bi bi-x-circle me-1"></i> Đã xảy ra lỗi khi lấy danh sách SKU.</td></tr>`;
                    }
                    alert("Đã xảy ra lỗi khi cố gắng lấy thông tin SKU thuộc kệ kho này.");
                });
        });
    }

    // Bootstrap Form Validation Check
    if (form) {
        form.addEventListener("submit", function (e) {
            if (!form.checkValidity()) {
                e.preventDefault();
                e.stopPropagation();
            }
            form.classList.add("was-validated");
        });
    }

    function initSearchableSelects() {
        const wrappers = document.querySelectorAll(".searchable-select-wrapper:not([data-initialized])");
        wrappers.forEach(wrapper => {
            wrapper.setAttribute("data-initialized", "true");
            const input = wrapper.querySelector(".searchable-select-input");
            const hidden = wrapper.querySelector("input[type='hidden']");
            const dropdown = wrapper.querySelector(".searchable-select-dropdown");
            const options = Array.from(wrapper.querySelectorAll(".searchable-select-option"));

            let selectedText = "";

            if (hidden && hidden.value) {
                const opt = options.find(o => o.dataset.value === hidden.value);
                if (opt) {
                    input.value = opt.textContent.trim();
                    selectedText = input.value;
                    opt.classList.add("is-selected");
                } else {
                    // Chỉ ghi đè giá trị nếu ô input hiển thị đang trống
                    if (!input.value) {
                        input.value = hidden.value;
                        selectedText = hidden.value;
                    } else {
                        selectedText = input.value;
                    }
                }
            }

            const showDropdown = () => {
                dropdown.classList.remove("d-none");
                filterOptions(input.value.trim());
            };
            input.addEventListener("focus", showDropdown);
            input.addEventListener("click", showDropdown);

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

                    if (hidden.id === "defaultZone" && typeof syncDefaultsToTable === "function") {
                        syncDefaultsToTable();
                    }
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
                    .normalize("NFD").replace(/[\u0300-\u036f]/g, ""); // Không dấu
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
    }

    initSearchableSelects();
});
