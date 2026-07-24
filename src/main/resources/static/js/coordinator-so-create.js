document.addEventListener("DOMContentLoaded", async function () {
    // === CONTAINER & TRIGGER CỦA KHÁCH HÀNG (THAY CHO NHÀ CUNG CẤP) ===
    const partnerContainer = document.getElementById("partnerDropdownContainer");
    const partnerTrigger = document.getElementById("partnerSelectTrigger");
    const partnerDropdown = document.getElementById("partnerSelectDropdown");
    const partnerOptions = document.querySelectorAll("#partnerSelectOptions .custom-select-option");
    const partnerHiddenInput = document.getElementById("partnerSelect");
    const partnerSearchInput = document.getElementById("partnerSearchInput");

    // === CONTAINER & TRIGGER CỦA SẢN PHẨM ===
    const productContainer = document.getElementById("productDropdownContainer");
    const productTrigger = document.getElementById("productSelectTrigger");
    const productDropdown = document.getElementById("productSelectDropdown");
    const productOptionsUl = document.getElementById("productSelectOptions");
    const productHiddenInput = document.getElementById("productSelectHidden");
    const productSearchInput = document.getElementById("productSearchInput");
    const productSelectFeedback = document.getElementById("productSelectFeedback");

    // === CONTAINER & TRIGGER CỦA SKU BIẾN THỂ ===
    const skuDropdownContainer = document.getElementById("skuDropdownContainer");
    const skuTrigger = document.getElementById("skuSelectTrigger");
    const skuDropdown = document.getElementById("skuSelectDropdown");
    const skuOptionsUl = document.getElementById("skuSelectOptions");
    const skuHiddenInput = document.getElementById("skuSelectHidden");
    const skuSearchInput = document.getElementById("skuSearchInput");
    const skuDuplicateFeedback = document.getElementById("skuDuplicateFeedback");

    const quantityInput = document.getElementById("quantityInput");
    const priceInput = document.getElementById("priceInput");
    const itemNoteInput = document.getElementById("itemNoteInput");
    const btnAddItem = document.getElementById("btnAddItem");
    const soItemsBody = document.getElementById("soItemsBody");
    const emptyTablePlaceholder = document.getElementById("emptyTablePlaceholder");
    const createSoForm = document.getElementById("createSoForm");

    const skuSelectFeedback = document.getElementById("skuSelectFeedback");
    const quantityFeedback = document.getElementById("quantityFeedback");
    const priceFeedback = document.getElementById("priceFeedback");
    const tableValidationFeedback = document.getElementById("tableValidationFeedback");
    const exceededFeedback = document.getElementById("quantityExceededFeedback");

    let currentSelectedSku = null;

    // Tạo mã đơn hàng tự động bắt đầu bằng SO-
    async function generate20CharHash(text) {
        const msgBuffer = new TextEncoder().encode(text);
        const hashBuffer = await crypto.subtle.digest('SHA-256', msgBuffer);
        const hashArray = Array.from(new Uint8Array(hashBuffer));
        const hashHex = hashArray.map(b => b.toString(16).padStart(2, '0')).join('');
        const prefix = "SO-";
        const hashPart = hashHex.substring(0, 10).toUpperCase();
        return prefix + hashPart;
    }

    async function applyGeneratedSoCode() {
        const soCodeInput = document.getElementById("soCode");
        const createdByInput = document.getElementById("createdBy");
        const createdDateInput = document.getElementById("createdDate");
        if (!soCodeInput || !createdByInput || !createdDateInput) return;

        const username = createdByInput.value.trim().toLowerCase();
        const timestamp = createdDateInput.value.trim();
        const rawData = `${username}-${timestamp}-${Math.random()}`;
        soCodeInput.value = await generate20CharHash(rawData);
    }
    await applyGeneratedSoCode();

    triggerToggleDropdown(partnerTrigger, partnerContainer, partnerSearchInput, [productContainer, skuDropdownContainer]);
    triggerToggleDropdown(productTrigger, productContainer, productSearchInput, [partnerContainer, skuDropdownContainer]);

    skuTrigger.addEventListener("click", function (e) {
        if (skuDropdownContainer.classList.contains("pe-none")) return;

        e.stopPropagation();
        skuDropdownContainer.classList.toggle("show");
        partnerContainer.classList.remove("show");
        productContainer.classList.remove("show");

        if (skuDropdownContainer.classList.contains("show") && skuSearchInput) {
            skuSearchInput.value = "";
            skuOptionsUl.querySelectorAll(".custom-select-option").forEach(li => li.style.display = "block");
            setTimeout(() => skuSearchInput.focus(), 50);
        }
    });

    if (partnerSearchInput) {
        partnerSearchInput.addEventListener("input", function () {
            const filterValue = this.value.trim().toLowerCase();
            partnerOptions.forEach(option => {
                const searchData = option.getAttribute("data-search").toLowerCase();
                option.style.setProperty("display", searchData.includes(filterValue) ? "block" : "none", "important");
            });
        });
    }

    if (productSearchInput) {
        productSearchInput.addEventListener("input", function () {
            const filterValue = this.value.trim().toLowerCase();
            const dynamicProductOptions = productOptionsUl.querySelectorAll(".custom-select-option");
            dynamicProductOptions.forEach(option => {
                const searchData = option.getAttribute("data-search") ? option.getAttribute("data-search").toLowerCase() : "";
                option.style.setProperty("display", searchData.includes(filterValue) ? "block" : "none", "important");
            });
        });
    }

    if (skuSearchInput) {
        skuSearchInput.addEventListener("input", function () {
            const filterValue = this.value.trim().toLowerCase();
            const dynamicSkuOptions = skuOptionsUl.querySelectorAll(".custom-select-option");
            dynamicSkuOptions.forEach(option => {
                const searchData = option.getAttribute("data-search") ? option.getAttribute("data-search").toLowerCase() : "";
                option.style.setProperty("display", searchData.includes(filterValue) ? "block" : "none", "important");
            });
        });
    }

    partnerOptions.forEach(option => {
        option.addEventListener("click", function (e) {
            e.stopPropagation();
            const partnerId = this.getAttribute("data-value");
            const partnerName = this.querySelector(".fw-semibold").textContent;

            partnerHiddenInput.value = partnerId;
            partnerTrigger.querySelector(".selected-text").textContent = partnerName;
            partnerTrigger.querySelector(".selected-text").classList.remove("text-muted");
            partnerContainer.classList.remove("show");

            const partnerSelectFeedback = document.getElementById("partnerSelectFeedback");
            if (partnerSelectFeedback) {
                partnerSelectFeedback.style.setProperty("display", "none", "important");
                partnerSelectFeedback.classList.add("d-none");
            }

            resetProductDropdownSelection();
            resetSkuDropdownSelection();
        });
    });

    if (productOptionsUl) {
        productOptionsUl.addEventListener("click", function (e) {
            const option = e.target.closest(".custom-select-option");
            if (!option) return;

            e.stopPropagation();
            const productId = option.getAttribute("data-value");
            const productName = option.querySelector(".fw-semibold").textContent;

            productHiddenInput.value = productId;
            productTrigger.querySelector(".selected-text").textContent = productName;
            productTrigger.querySelector(".selected-text").classList.remove("text-muted");
            if (productSelectFeedback) productSelectFeedback.classList.add("d-none");
            productContainer.classList.remove("show");

            resetSkuDropdownSelection();

            if (productId) {
                fetchSkusByProduct(productId);
            }
        });
    }

    function fetchSkusByProduct(productId) {
        skuTrigger.querySelector(".selected-text").textContent = "Đang tải danh sách biến thể...";

        fetch(`/coordinator/sales-orders/create/api/skus?productId=${productId}`)
            .then(response => {
                if (!response.ok) throw new Error("Không thể kết nối đến máy chủ");
                return response.json();
            })
            .then(skuList => {
                skuOptionsUl.innerHTML = "";

                if (skuList.length === 0) {
                    skuOptionsUl.innerHTML = `<li class="text-muted text-center p-3 small">Sản phẩm này hiện chưa cấu hình biến thể.</li>`;
                    skuTrigger.querySelector(".selected-text").textContent = "-- Không có biến thể tương thích --";
                    return;
                }

                const activeSkus = skuList.filter(sku => (sku.availableStock ?? 0) > 0);

                if (activeSkus.length === 0) {
                    skuOptionsUl.innerHTML = `<li class="text-danger text-center p-3 small">Tất cả biến thể của sản phẩm này đã hết hàng.</li>`;
                    skuTrigger.querySelector(".selected-text").textContent = "-- Hết hàng khả dụng --";
                    return;
                }

                skuTrigger.querySelector(".selected-text").textContent = "-- Chọn kích cỡ, màu sắc (Mã SKU) --";

                activeSkus.forEach(sku => {
                    const li = document.createElement("li");
                    li.className = "custom-select-option";

                    const availableQty = sku.availableStock ?? 0;

                    li.setAttribute("data-value", sku.id);
                    li.setAttribute("data-code", sku.code);
                    li.setAttribute("data-name", sku.productName);
                    li.setAttribute("data-variant", `${sku.colorName} / ${sku.sizeName}`);
                    li.setAttribute("data-available", availableQty);
                    li.setAttribute("data-search", `${sku.productName} ${sku.code}`.toLowerCase());

                    li.innerHTML = `
                    <div class="d-flex justify-content-between align-items-center w-100">
                        <div class="d-flex align-items-center">
                            ${sku.imageUrl ? `<img src="${sku.imageUrl}" class="rounded me-2" style="width: 32px; height: 32px; object-fit: cover;">` : ''}
                            <div>
                                 ${sku.colorName} / ${sku.sizeName}
                            </div>
                        </div>
                        <span class="badge bg-success text-white small ms-2">
                            Khả dụng: ${availableQty}
                        </span>
                    </div>`;

                    li.addEventListener("click", function (e) {
                        e.stopPropagation();

                        skuHiddenInput.value = this.getAttribute("data-value");
                        skuTrigger.querySelector(".selected-text").textContent =
                            `${sku.colorName} / ${sku.sizeName} (Sẵn có: ${availableQty})`;
                        skuTrigger.querySelector(".selected-text").classList.remove("text-muted");

                        if (skuSelectFeedback) skuSelectFeedback.classList.add("d-none");

                        currentSelectedSku = {
                            id: this.getAttribute("data-value"),
                            code: this.getAttribute("data-code"),
                            name: this.getAttribute("data-name"),
                            variant: this.getAttribute("data-variant"),
                            available: parseInt(availableQty)
                        };

                        quantityInput.value = "1";
                        priceInput.value = "1000";
                        if (quantityFeedback) quantityFeedback.classList.add("d-none");
                        skuDropdownContainer.classList.remove("show");

                        unlockInputFieldsSection();
                    });

                    skuOptionsUl.appendChild(li);
                });

                skuDropdownContainer.classList.remove("pe-none", "opacity-50");
            })
            .catch(error => {
                console.error("Lỗi:", error);
                skuTrigger.querySelector(".selected-text").textContent = "Lỗi tải dữ liệu biến thể!";
            });
    }

    if (quantityInput) {
        quantityInput.addEventListener("input", function() {
            const val = parseInt(this.value);
            const exceededFeedback = document.getElementById("quantityExceededFeedback");

            if (!isNaN(val) && val > 0) {
                if (quantityFeedback) quantityFeedback.classList.add("d-none");

                if (currentSelectedSku && val > currentSelectedSku.available) {
                    if (exceededFeedback) exceededFeedback.classList.remove("d-none");
                } else {
                    if (exceededFeedback) exceededFeedback.classList.add("d-none");
                }
            }
        });
    }

    if (priceInput) {
        priceInput.addEventListener("input", function() {
            const val = parseInt(this.value);
            if (!isNaN(val) && val > 0 && priceFeedback) {
                priceFeedback.classList.add("d-none");
            }
        });
    }

    btnAddItem.addEventListener("click", function () {
        let hasError = false;

        if (!productHiddenInput.value) {
            if (productSelectFeedback) productSelectFeedback.classList.remove("d-none");
            hasError = true;
        }

        if (!currentSelectedSku || !skuHiddenInput.value) {
            if (skuSelectFeedback) skuSelectFeedback.classList.remove("d-none");
            hasError = true;
        }

        const qty = parseInt(quantityInput.value);
        if (isNaN(qty) || qty <= 0) {
            if (quantityFeedback) quantityFeedback.classList.remove("d-none");
            quantityInput.focus();
            hasError = true;
        }

        if (!hasError && currentSelectedSku && qty > currentSelectedSku.available) {
            if (exceededFeedback) exceededFeedback.classList.remove("d-none");
            quantityInput.focus();
            hasError = true;
        } else {
            if (exceededFeedback) exceededFeedback.classList.add("d-none");
        }

        const price = parseInt(priceInput.value);
        if (isNaN(price) || price <= 0) {
            if (priceFeedback) priceFeedback.classList.remove("d-none");
            priceInput.focus();
            hasError = true;
        }

        if (hasError) return;

        const note = itemNoteInput.value.trim();
        if (emptyTablePlaceholder) emptyTablePlaceholder.style.setProperty("display", "none", "important");
        if (tableValidationFeedback) {
            tableValidationFeedback.style.setProperty("display", "none", "important");
            tableValidationFeedback.classList.add("d-none");
        }

        const existingRow = document.querySelector(`#soItemsBody tr[data-sku-id="${currentSelectedSku.id}"]`);
        if (existingRow) {
            const skuDuplicateFeedback = document.getElementById("skuDuplicateFeedback");
            if (skuDuplicateFeedback) {
                skuDuplicateFeedback.classList.remove("d-none");
            }
            if (skuTrigger) skuTrigger.focus();
            return;
        }

        const skuDuplicateFeedback = document.getElementById("skuDuplicateFeedback");
        if (skuDuplicateFeedback) skuDuplicateFeedback.classList.add("d-none");

        const tr = document.createElement("tr");
        tr.setAttribute("data-sku-id", currentSelectedSku.id);
        const displayNote = note || '-';

        tr.innerHTML = `
        <td class="fw-semibold text-dark">${currentSelectedSku.name}</td>
        <td class="text-center"><span class="badge bg-light text-dark border">${currentSelectedSku.variant}</span></td>
        <td class="text-center fw-bold item-qty">${qty}</td>
        <td class="text-center fw-bold item-price">${price}</td>
        <td class="text-center fw-bold total-price">${(qty * price)}</td>
        <td class="text-muted small item-note item-note-cell" title="${displayNote}">${displayNote}</td>
        <td class="text-center">
            <button type="button" class="btn btn-sm btn-link text-danger p-0 btn-delete-item" title="Xóa mặt hàng">
                <i class="fa-solid fa-trash-can"></i>
            </button>
        </td>
    `;

        tr.querySelector(".btn-delete-item").addEventListener("click", () => {
            tr.remove();
            if (soItemsBody.querySelectorAll("tr:not(#emptyTablePlaceholder)").length === 0) {
                emptyTablePlaceholder.style.setProperty("display", "table-row", "important");
            }
            updateGrandTotal();
        });

        soItemsBody.appendChild(tr);

        updateGrandTotal();

        quantityInput.value = "1";
        priceInput.value = "1000";
        itemNoteInput.value = "";
        resetProductDropdownSelection();
        resetSkuDropdownSelection();
    });

    function triggerToggleDropdown(triggerEl, containerEl, searchInputEl, otherContainersArr) {
        triggerEl.addEventListener("click", function (e) {
            e.stopPropagation();
            containerEl.classList.toggle("show");
            if (otherContainersArr) {
                otherContainersArr.forEach(c => c.classList.remove("show"));
            }
            if (containerEl.classList.contains("show") && searchInputEl) {
                searchInputEl.value = "";
                setTimeout(() => searchInputEl.focus(), 50);
            }
        });
    }

    function unlockInputFieldsSection() {
        quantityInput.removeAttribute("disabled");
        priceInput.removeAttribute("disabled");
        itemNoteInput.removeAttribute("disabled");
        btnAddItem.removeAttribute("disabled");
    }

    function lockInputFieldsSection() {
        quantityInput.setAttribute("disabled", "true");
        priceInput.setAttribute("disabled", "true");
        itemNoteInput.setAttribute("disabled", "true");
        btnAddItem.setAttribute("disabled", "true");
        quantityInput.value = "";
        priceInput.value = "";
        itemNoteInput.value = "";
    }

    function resetProductDropdownSelection() {
        productHiddenInput.value = "";
        productTrigger.querySelector(".selected-text").textContent = "-- Chọn sản phẩm --";
        productTrigger.querySelector(".selected-text").classList.add("text-muted");
        if (productSelectFeedback) productSelectFeedback.classList.add("d-none");
    }

    function resetSkuDropdownSelection() {
        skuHiddenInput.value = "";
        skuTrigger.querySelector(".selected-text").textContent = "-- Chọn kích cỡ, màu sắc (Mã SKU) --";
        skuTrigger.querySelector(".selected-text").classList.add("text-muted");
        skuOptionsUl.innerHTML = '<li class="text-muted text-center py-2 small">Vui lòng chọn Sản phẩm trước...</li>';
        skuDropdownContainer.classList.add("pe-none", "opacity-50");
        currentSelectedSku = null;

        if (skuSelectFeedback) skuSelectFeedback.classList.add("d-none");
        if (quantityFeedback) quantityFeedback.classList.add("d-none");
        if (skuDuplicateFeedback) skuDuplicateFeedback.classList.add("d-none");
        lockInputFieldsSection();
    }

    createSoForm.addEventListener("submit", function (e) {
        let hasSubmitError = false;

        const partnerSelectFeedback = document.getElementById("partnerSelectFeedback");
        if (!partnerHiddenInput.value) {
            e.preventDefault();
            if (partnerSelectFeedback) {
                partnerSelectFeedback.style.setProperty("display", "block", "important");
                partnerSelectFeedback.classList.remove("d-none");
            }
            hasSubmitError = true;
        } else {
            if (partnerSelectFeedback) {
                partnerSelectFeedback.style.setProperty("display", "none", "important");
                partnerSelectFeedback.classList.add("d-none");
            }
        }

        const rows = soItemsBody.querySelectorAll("tr:not(#emptyTablePlaceholder)");
        if (rows.length === 0) {
            e.preventDefault();
            if (tableValidationFeedback) {
                tableValidationFeedback.classList.remove("d-none");
                tableValidationFeedback.style.setProperty("display", "block", "important");
            }

            if (!hasSubmitError && tableValidationFeedback) {
                tableValidationFeedback.scrollIntoView({ behavior: 'smooth', block: 'center' });
            }
            hasSubmitError = true;
        }

        if (hasSubmitError) {
            if (!partnerHiddenInput.value) {
                partnerTrigger.scrollIntoView({ behavior: 'smooth', block: 'center' });
            }
            return;
        }

        createSoForm.querySelectorAll(".dynamic-so-item").forEach(el => el.remove());

        rows.forEach((row, index) => {
            const skuId = row.getAttribute("data-sku-id");
            const quantity = row.querySelector(".item-qty").textContent.trim();
            const price = row.querySelector(".item-price").textContent.trim();
            const note = row.querySelector(".item-note").textContent.trim();

            createHiddenInput(`items[${index}].skuId`, skuId);
            createHiddenInput(`items[${index}].quantity`, quantity);
            createHiddenInput(`items[${index}].price`, price);
            createHiddenInput(`items[${index}].note`, note === '-' ? '' : note);
        });
    });

    function createHiddenInput(name, value) {
        const input = document.createElement("input");
        input.type = "hidden";
        input.name = name;
        input.value = value;
        input.className = "dynamic-so-item";
        createSoForm.appendChild(input);
    }

    function updateGrandTotal() {
        const rows = document.querySelectorAll("#soItemsBody tr:not(#emptyTablePlaceholder)");
        let grandTotal = 0;

        rows.forEach(row => {
            const totalCell = row.querySelector(".total-price");
            if (totalCell) {
                const rowTotal = parseInt(totalCell.textContent.trim()) || 0;
                grandTotal += rowTotal;
            }
        });

        const footerTotal = document.getElementById("grandTotalValue");
        const footerSection = document.getElementById("soTableFooter");

        if (footerTotal) {
            footerTotal.textContent = grandTotal.toLocaleString('vi-VN') + " VNĐ";
        }

        if (footerSection) {
            footerSection.style.display = rows.length > 0 ? "table-footer-group" : "none";
        }
    }

    if (partnerDropdown) partnerDropdown.addEventListener("click", (e) => e.stopPropagation());
    if (productDropdown) productDropdown.addEventListener("click", (e) => e.stopPropagation());
    if (skuDropdown) skuDropdown.addEventListener("click", (e) => e.stopPropagation());

    document.addEventListener("click", function () {
        partnerContainer.classList.remove("show");
        productContainer.classList.remove("show");
        skuDropdownContainer.classList.remove("show");
    });

    // TỰ ĐỘNG CHỌN PARTNER NẾU CÓ TRUYỀN ID TỪ CONTROLLER (TỪ TRANG DANH MỤC SANG)
    const preSelectedPartnerId = partnerHiddenInput.value;
    if (preSelectedPartnerId) {
        const optionToSelect = document.querySelector(`#partnerSelectOptions .custom-select-option[data-value='${preSelectedPartnerId}']`);
        if (optionToSelect) {
            optionToSelect.click();
        }
    }
});