document.addEventListener("DOMContentLoaded", async function () {
    // === CONTAINER & TRIGGER CỦA NHÀ CUNG CẤP ===
    const supplierContainer = document.getElementById("supplierDropdownContainer");
    const supplierTrigger = document.getElementById("supplierSelectTrigger");
    const supplierDropdown = document.getElementById("supplierSelectDropdown");
    const supplierOptions = document.querySelectorAll("#supplierSelectOptions .custom-select-option");
    const supplierHiddenInput = document.getElementById("supplierSelect");
    const supplierSearchInput = document.getElementById("supplierSearchInput");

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
    const poItemsBody = document.getElementById("poItemsBody");
    const emptyTablePlaceholder = document.getElementById("emptyTablePlaceholder");
    const createPoForm = document.getElementById("createPoForm");

    const skuSelectFeedback = document.getElementById("skuSelectFeedback");
    const quantityFeedback = document.getElementById("quantityFeedback");
    const priceFeedback = document.getElementById("priceFeedback");
    const tableValidationFeedback = document.getElementById("tableValidationFeedback");

    let currentSelectedSku = null;

    async function generate20CharHash(text) {
        const msgBuffer = new TextEncoder().encode(text);
        const hashBuffer = await crypto.subtle.digest('SHA-256', msgBuffer);
        const hashArray = Array.from(new Uint8Array(hashBuffer));
        const hashHex = hashArray.map(b => b.toString(16).padStart(2, '0')).join('');
        const prefix = "PO-";
        const hashPart = hashHex.substring(0, 10).toUpperCase();
        return prefix + hashPart;
    }

    async function applyGeneratedPoCode() {
        const poCodeInput = document.getElementById("poCode");
        const createdByInput = document.getElementById("createdBy");
        const createdDateInput = document.getElementById("createdDate");
        if (!poCodeInput || !createdByInput || !createdDateInput) return;

        const username = createdByInput.value.trim().toLowerCase();
        const timestamp = createdDateInput.value.trim();
        const rawData = `${username}-${timestamp}-${Math.random()}`;
        poCodeInput.value = await generate20CharHash(rawData);
    }
    await applyGeneratedPoCode();

    // === AUTO-PRESELECT sản phẩm + SKU nếu đến từ nút "Tạo PO" trên dashboard ===
    const preselectSkuId   = document.getElementById('preselectSkuId')?.value;
    const preselectProdId  = document.getElementById('preselectProductId')?.value;
    if (preselectProdId) {
        // 1. Tìm option product tương ứng và set giá trị
        const productOption = productOptionsUl.querySelector(`.custom-select-option[data-value="${preselectProdId}"]`);
        if (productOption) {
            const productName = productOption.querySelector('.fw-semibold')?.textContent?.trim() || '';
            productHiddenInput.value = preselectProdId;
            productTrigger.querySelector('.selected-text').textContent = productName;
            productTrigger.querySelector('.selected-text').classList.remove('text-muted');
        }
        // 2. Load danh sách SKU và tự động chọn SKU tương ứng
        fetchSkusByProduct(preselectProdId, preselectSkuId || null);
    }

    triggerToggleDropdown(supplierTrigger, supplierContainer, supplierSearchInput, [productContainer, skuDropdownContainer]);
    triggerToggleDropdown(productTrigger, productContainer, productSearchInput, [supplierContainer, skuDropdownContainer]);

    skuTrigger.addEventListener("click", function (e) {
        if (skuDropdownContainer.classList.contains("pe-none")) return;

        e.stopPropagation();
        skuDropdownContainer.classList.toggle("show");
        supplierContainer.classList.remove("show");
        productContainer.classList.remove("show");

        if (skuDropdownContainer.classList.contains("show") && skuSearchInput) {
            skuSearchInput.value = "";
            skuOptionsUl.querySelectorAll(".custom-select-option").forEach(li => li.style.display = "block");
            setTimeout(() => skuSearchInput.focus(), 50);
        }
    });

    if (supplierSearchInput) {
        supplierSearchInput.addEventListener("input", function () {
            const filterValue = this.value.trim().toLowerCase();
            supplierOptions.forEach(option => {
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

    supplierOptions.forEach(option => {
        option.addEventListener("click", function (e) {
            e.stopPropagation();
            const supplierId = this.getAttribute("data-value");
            const supplierName = this.querySelector(".fw-semibold").textContent;

            supplierHiddenInput.value = supplierId;
            supplierTrigger.querySelector(".selected-text").textContent = supplierName;
            supplierTrigger.querySelector(".selected-text").classList.remove("text-muted");
            supplierContainer.classList.remove("show");

            const supplierSelectFeedback = document.getElementById("supplierSelectFeedback");
            if (supplierSelectFeedback) {
                supplierSelectFeedback.style.setProperty("display", "none", "important");
                supplierSelectFeedback.classList.add("d-none");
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

    // preselectSkuId: nếu khác null, tự động click vào SKU đó sau khi load xong
    function fetchSkusByProduct(productId, preselectSkuId = null) {
        skuTrigger.querySelector(".selected-text").textContent = "Đang tải danh sách biến thể...";

        fetch(`/coordinator/purchase-orders/create/api/skus?productId=${productId}`)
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

                skuTrigger.querySelector(".selected-text").textContent = "-- Chọn kích cỡ, màu sắc (Mã SKU) --";

                skuList.forEach(sku => {
                    const li = document.createElement("li");
                    li.className = "custom-select-option";

                    const stockQty = sku.stockQuantity ?? 0;

                    li.setAttribute("data-value", sku.id);
                    li.setAttribute("data-code", sku.code);
                    li.setAttribute("data-name", sku.productName);
                    li.setAttribute("data-variant", `${sku.colorName} / ${sku.sizeName}`);
                    li.setAttribute("data-stock", stockQty);
                    li.setAttribute("data-search", `${sku.productName} ${sku.code}`.toLowerCase());

                    li.innerHTML = `
                        <div class="d-flex justify-content-between align-items-center w-100">
                            <div class="d-flex align-items-center">
                                ${sku.imageUrl ? `<img src="${sku.imageUrl}" class="rounded me-2" style="width: 32px; height: 32px; object-fit: cover;">` : ''}
                                <div>
                                     ${sku.colorName} / ${sku.sizeName}
                                </div>
                            </div>
                            <span class="badge bg-secondary text-white small ms-2">
                                Tồn kho: ${stockQty}
                            </span>
                        </div>`;

                    li.addEventListener("click", function (e) {
                        e.stopPropagation();

                        skuHiddenInput.value = this.getAttribute("data-value");

                        skuTrigger.querySelector(".selected-text").textContent =
                            `${sku.colorName} / ${sku.sizeName} (Hiện có: ${stockQty})`;
                        skuTrigger.querySelector(".selected-text").classList.remove("text-muted");

                        if (skuSelectFeedback) skuSelectFeedback.classList.add("d-none");

                        currentSelectedSku = {
                            id: this.getAttribute("data-value"),
                            code: this.getAttribute("data-code"),
                            name: this.getAttribute("data-name"),
                            variant: this.getAttribute("data-variant"),
                            stock: stockQty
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

                // Tự động chọn SKU nếu được gọi từ preselect
                if (preselectSkuId) {
                    const targetLi = skuOptionsUl.querySelector(`.custom-select-option[data-value="${preselectSkuId}"]`);
                    if (targetLi) targetLi.click();
                }
            })
            .catch(error => {
                console.error("Lỗi:", error);
                skuTrigger.querySelector(".selected-text").textContent = "Lỗi tải dữ liệu biến thể!";
            });
    }

    if (quantityInput) {
        quantityInput.addEventListener("input", function() {
            const val = parseInt(this.value);
            if (!isNaN(val) && val > 0 && quantityFeedback) {
                quantityFeedback.classList.add("d-none");
            }
        });
    }

    if (priceInput) {
        priceInput.addEventListener("input", function() {
            const val = parseInt(this.value);
            if (!isNaN(val) && val > 0 && priceFeedback) {
                quantityFeedback.classList.add("d-none");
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

        const existingRow = document.querySelector(`#poItemsBody tr[data-sku-id="${currentSelectedSku.id}"]`);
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
            if (poItemsBody.querySelectorAll("tr:not(#emptyTablePlaceholder)").length === 0) {
                emptyTablePlaceholder.style.setProperty("display", "table-row", "important");
            }
            updateGrandTotal();
        });

        poItemsBody.appendChild(tr);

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

    createPoForm.addEventListener("submit", function (e) {
        let hasSubmitError = false;

        const supplierSelectFeedback = document.getElementById("supplierSelectFeedback");
        if (!supplierHiddenInput.value) {
            e.preventDefault(); // Chặn gửi form
            if (supplierSelectFeedback) {
                supplierSelectFeedback.style.setProperty("display", "block", "important");
                supplierSelectFeedback.classList.remove("d-none");
            }
            hasSubmitError = true;
        } else {
            if (supplierSelectFeedback) {
                supplierSelectFeedback.style.setProperty("display", "none", "important");
                supplierSelectFeedback.classList.add("d-none");
            }
        }

        const rows = poItemsBody.querySelectorAll("tr:not(#emptyTablePlaceholder)");
        if (rows.length === 0) {
            e.preventDefault(); // Chặn gửi form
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
            if (!supplierHiddenInput.value) {
                supplierTrigger.scrollIntoView({ behavior: 'smooth', block: 'center' });
            }
            return;
        }

        createPoForm.querySelectorAll(".dynamic-po-item").forEach(el => el.remove());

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
        input.className = "dynamic-po-item";
        createPoForm.appendChild(input);
    }

    function updateGrandTotal() {
        const rows = document.querySelectorAll("#poItemsBody tr:not(#emptyTablePlaceholder)");
        let grandTotal = 0;

        rows.forEach(row => {
            const totalCell = row.querySelector(".total-price");
            if (totalCell) {
                const rowTotal = parseInt(totalCell.textContent.trim()) || 0;
                grandTotal += rowTotal;
            }
        });

        const footerTotal = document.getElementById("grandTotalValue");
        const footerSection = document.getElementById("poTableFooter");

        if (footerTotal) {
            footerTotal.textContent = grandTotal.toLocaleString('vi-VN') + " VNĐ";
        }

        if (footerSection) {
            footerSection.style.display = rows.length > 0 ? "table-footer-group" : "none";
        }
    }


    if (supplierDropdown) supplierDropdown.addEventListener("click", (e) => e.stopPropagation());
    if (productDropdown) productDropdown.addEventListener("click", (e) => e.stopPropagation());
    if (skuDropdown) skuDropdown.addEventListener("click", (e) => e.stopPropagation());

    document.addEventListener("click", function () {
        supplierContainer.classList.remove("show");
        productContainer.classList.remove("show");
        skuDropdownContainer.classList.remove("show");
    });

    // ====================================================================
    // TỰ ĐỘNG CHỌN NHÀ CUNG CẤP NẾU CÓ TRUYỀN ID QUA URL (Từ trang Danh sách)
    // ====================================================================
    const urlParams = new URLSearchParams(window.location.search);
    const preselectedSupplierId = urlParams.get('supplierId');

    if (preselectedSupplierId) {
        // Tìm thẻ <li> chứa nhà cung cấp tương ứng với ID trên URL
        const targetOption = document.querySelector(`#supplierSelectOptions .custom-select-option[data-value='${preselectedSupplierId}']`);
        if (targetOption) {
            // Giả lập một thao tác Click chuột của người dùng vào thẻ đó
            // Việc này sẽ tự động gọi toàn bộ logic đổi tên, gán hidden input mà bạn đã viết ở trên
            targetOption.click();
        }
    }
});