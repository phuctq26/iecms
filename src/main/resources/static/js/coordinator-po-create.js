document.addEventListener("DOMContentLoaded", async function () {
    const supplierContainer = document.getElementById("supplierDropdownContainer");
    const supplierTrigger = document.getElementById("supplierSelectTrigger");
    const supplierDropdown = document.getElementById("supplierSelectDropdown");
    const supplierOptions = document.querySelectorAll("#supplierSelectOptions .custom-select-option");
    const supplierHiddenInput = document.getElementById("supplierSelect");
    const supplierSearchInput = document.getElementById("supplierSearchInput");

    const skuDropdownContainer = document.getElementById("skuDropdownContainer");
    const skuTrigger = document.getElementById("skuSelectTrigger");
    const skuDropdown = document.getElementById("skuSelectDropdown");
    const skuOptionsUl = document.getElementById("skuSelectOptions");
    const skuHiddenInput = document.getElementById("skuSelectHidden");
    const skuSearchInput = document.getElementById("skuSearchInput");
    const skuInputSection = document.getElementById("skuInputSection");

    const supplierAlertText = document.getElementById("supplierAlertText");
    const quantityInput = document.getElementById("quantityInput");
    const itemNoteInput = document.getElementById("itemNoteInput");
    const btnAddItem = document.getElementById("btnAddItem");

    const poItemsBody = document.getElementById("poItemsBody");
    const emptyTablePlaceholder = document.getElementById("emptyTablePlaceholder");
    const createPoForm = document.getElementById("createPoForm");

    const skuSelectFeedback = document.getElementById("skuSelectFeedback");
    const quantityFeedback = document.getElementById("quantityFeedback");
    const tableValidationFeedback = document.getElementById("tableValidationFeedback");

    let currentSelectedSku = null;

    async function generate20CharHash(text) {
        const msgBuffer = new TextEncoder().encode(text);
        const hashBuffer = await crypto.subtle.digest('SHA-256', msgBuffer);
        const hashArray = Array.from(new Uint8Array(hashBuffer));
        const hashHex = hashArray.map(b => b.toString(16).padStart(2, '0')).join('');

        const prefix = "PO-";
        const hashPart = hashHex.substring(0, 20 - prefix.length).toUpperCase();
        return prefix + hashPart;
    }

    async function applyGeneratedPoCode() {
        const poCodeInput = document.getElementById("poCode");
        const createdByInput = document.getElementById("createdBy");
        const createdDateInput = document.getElementById("createdDate");

        if (!poCodeInput || !createdByInput || !createdDateInput) return;

        const username = createdByInput.value.trim().toLowerCase();
        const timestamp = createdDateInput.value.trim();
        const rawData = `${username}-${timestamp}`;

        const finalPoCode = await generate20CharHash(rawData);
        poCodeInput.value = finalPoCode;
    }
    await applyGeneratedPoCode();

    triggerToggleDropdown(supplierTrigger, supplierContainer, supplierSearchInput, skuDropdownContainer);

    supplierOptions.forEach(option => {
        option.addEventListener("click", function (e) {
            e.stopPropagation();
            const supplierId = this.getAttribute("data-value");
            const supplierName = this.querySelector(".fw-semibold").textContent;

            supplierHiddenInput.value = supplierId;
            supplierTrigger.querySelector(".selected-text").textContent = supplierName;
            supplierTrigger.querySelector(".selected-text").classList.remove("text-muted");
            supplierContainer.classList.remove("show");

            clearTableItems();
            resetSkuDropdownSelection();

            fetchSkusBySupplier(supplierId);
        });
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

    skuTrigger.addEventListener("click", function (e) {
        if (skuInputSection.classList.contains("pe-none")) return;

        e.stopPropagation();
        skuDropdownContainer.classList.toggle("show");
        supplierContainer.classList.remove("show");

        if (skuDropdownContainer.classList.contains("show") && skuSearchInput) {
            skuSearchInput.value = "";
            skuOptionsUl.querySelectorAll(".custom-select-option").forEach(li => li.style.display = "block");
            setTimeout(() => skuSearchInput.focus(), 50);
        }
    });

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

    function fetchSkusBySupplier(supplierId) {
        skuTrigger.querySelector(".selected-text").textContent = "Đang tải sản phẩm từ nhà cung cấp...";

        fetch(`/coordinator/purchase-orders/create/api/skus?supplierId=${supplierId}`)
            .then(response => {
                if (!response.ok) throw new Error("Không thể kết nối đến máy chủ");
                return response.json();
            })
            .then(skuList => {
                skuOptionsUl.innerHTML = "";

                if (skuList.length === 0) {
                    skuOptionsUl.innerHTML = `<li class="text-muted text-center p-3 small">Nhà cung cấp này hiện chưa có mặt hàng nào.</li>`;
                    skuTrigger.querySelector(".selected-text").textContent = "-- Không có sản phẩm phù hợp --";
                    return;
                }

                skuList.forEach(sku => {
                    const li = document.createElement("li");
                    li.className = "custom-select-option";

                    li.setAttribute("data-value", sku.id);
                    li.setAttribute("data-code", sku.code);
                    li.setAttribute("data-name", sku.productName);
                    li.setAttribute("data-variant", `${sku.colorName} / ${sku.sizeName}`);
                    li.setAttribute("data-search", `${sku.productName} ${sku.code}`.toLowerCase());

                    li.innerHTML = `
                        <div class="d-flex justify-content-between align-items-center">
                            <div class="d-flex align-items-center">
                                ${sku.imageUrl ? `<img src="${sku.imageUrl}" class="rounded me-2" style="width: 32px; height: 32px; object-fit: cover;">` : ''}
                                <div>
                                    <div class="fw-semibold text-dark">${sku.productName}</div>
                                    <small class="text-muted">
                                        <span class="badge bg-secondary-subtle text-secondary small me-1">${sku.productCode}</span>
                                        <span>${sku.code}</span> • 
                                        Màu/Cỡ: <span class="fw-medium">${sku.colorName}/${sku.sizeName}</span>
                                    </small>
                                </div>
                            </div>
                        </div>`;

                    li.addEventListener("click", function (e) {
                        e.stopPropagation();

                        skuHiddenInput.value = this.getAttribute("data-value");
                        skuTrigger.querySelector(".selected-text").textContent = `${sku.productName} (${sku.code})`;
                        skuTrigger.querySelector(".selected-text").classList.remove("text-muted");

                        if (skuSelectFeedback) skuSelectFeedback.classList.add("d-none");

                        currentSelectedSku = {
                            id: this.getAttribute("data-value"),
                            code: this.getAttribute("data-code"),
                            name: this.getAttribute("data-name"),
                            variant: this.getAttribute("data-variant"),
                            price: parseFloat(this.getAttribute("data-price"))
                        };

                        quantityInput.value = "1";
                        if (quantityFeedback) quantityFeedback.classList.add("d-none");
                        skuDropdownContainer.classList.remove("show");
                    });

                    skuOptionsUl.appendChild(li);
                });

                unlockSkuSection();
            })
            .catch(error => {
                console.error("Lỗi:", error);
                skuTrigger.querySelector(".selected-text").textContent = "Lỗi tải sản phẩm, vui lòng thử lại!";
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

    btnAddItem.addEventListener("click", function () {
        let hasError = false;

        if (!currentSelectedSku || !skuHiddenInput.value) {
            if (skuSelectFeedback) skuSelectFeedback.classList.remove("d-none");
            hasError = true;
        } else {
            if (skuSelectFeedback) skuSelectFeedback.classList.add("d-none");
        }

        const qty = parseInt(quantityInput.value);
        if (isNaN(qty) || qty <= 0) {
            if (quantityFeedback) quantityFeedback.classList.remove("d-none");
            quantityInput.focus();
            hasError = true;
        } else {
            if (quantityFeedback) quantityFeedback.classList.add("d-none");
        }

        if (hasError) return;

        const note = itemNoteInput.value.trim();

        if (emptyTablePlaceholder) {
            emptyTablePlaceholder.style.setProperty("display", "none", "important");
        }
        if (tableValidationFeedback) {
            tableValidationFeedback.style.setProperty("display", "none", "important");
            tableValidationFeedback.classList.add("d-none");
        }

        const existingRow = document.querySelector(`#poItemsBody tr[data-sku-id="${currentSelectedSku.id}"]`);
        if (existingRow) {
            const qtyCell = existingRow.querySelector(".item-qty");
            const noteCell = existingRow.querySelector(".item-note");

            const oldQty = parseInt(qtyCell.textContent);
            qtyCell.textContent = oldQty + qty;

            if (note !== "") {
                const currentNoteText = noteCell.textContent.trim();
                const updatedNote = (currentNoteText === "" || currentNoteText === "-")
                    ? note
                    : `${currentNoteText}; ${note}`;

                noteCell.textContent = updatedNote;
                noteCell.setAttribute("title", updatedNote);
            }
        } else {
            const tr = document.createElement("tr");
            tr.setAttribute("data-sku-id", currentSelectedSku.id);

            const displayNote = note || '-';

            tr.innerHTML = `
                <td class="ps-3 fw-medium text-primary">${currentSelectedSku.code}</td>
                <td class="fw-semibold text-dark">${currentSelectedSku.name}</td>
                <td class="text-center"><span class="badge bg-light text-dark border">${currentSelectedSku.variant}</span></td>
                <td class="text-center fw-bold item-qty">${qty}</td>
                <td class="text-muted small item-note item-note-cell" title="${displayNote}">${displayNote}</td>
                <td class="text-center">
                    <button type="button" class="btn btn-sm btn-link text-danger p-0 btn-delete-item" title="Xóa mặt hàng">
                        <i class="fa-solid fa-trash-can"></i>
                    </button>
                </td>
            `;

            tr.querySelector(".btn-delete-item").addEventListener("click", function () {
                tr.remove();
            });

            poItemsBody.appendChild(tr);
        }

        quantityInput.value = "";
        itemNoteInput.value = "";
        skuHiddenInput.value = "";
        skuTrigger.querySelector(".selected-text").textContent = "-- Chọn biến thể SKU cần nhập --";
        skuTrigger.querySelector(".selected-text").classList.add("text-muted");
        currentSelectedSku = null;
    });

    function clearTableItems() {
        const rows = poItemsBody.querySelectorAll("tr:not(#emptyTablePlaceholder)");
        rows.forEach(r => r.remove());
    }

    function triggerToggleDropdown(triggerEl, containerEl, searchInputEl, otherContainerEl) {
        triggerEl.addEventListener("click", function (e) {
            e.stopPropagation();
            containerEl.classList.toggle("show");
            if (otherContainerEl) otherContainerEl.classList.remove("show");

            if (containerEl.classList.contains("show") && searchInputEl) {
                searchInputEl.value = "";
                setTimeout(() => searchInputEl.focus(), 50);
            }
        });
    }

    function unlockSkuSection() {
        skuInputSection.classList.remove("pe-none", "opacity-50");
        if (supplierAlertText) supplierAlertText.style.display = "none";

        skuTrigger.querySelector(".selected-text").textContent = "-- Chọn biến thể SKU cần nhập --";
        skuTrigger.querySelector(".selected-text").classList.add("text-muted");

        quantityInput.removeAttribute("disabled");
        itemNoteInput.removeAttribute("disabled");
        btnAddItem.removeAttribute("disabled");
    }

    function resetSkuDropdownSelection() {
        skuHiddenInput.value = "";
        skuTrigger.querySelector(".selected-text").textContent = "-- Chọn biến thể SKU cần nhập --";
        skuTrigger.querySelector(".selected-text").classList.add("text-muted");
        skuOptionsUl.innerHTML = "";
        currentSelectedSku = null;

        if (skuSelectFeedback) skuSelectFeedback.classList.add("d-none");
        if (quantityFeedback) quantityFeedback.classList.add("d-none");
    }

    createPoForm.addEventListener("submit", function (e) {
        const rows = poItemsBody.querySelectorAll("tr:not(#emptyTablePlaceholder)");

        if (rows.length === 0) {
            e.preventDefault(); // Ngăn chặn submit form

            if (tableValidationFeedback) {
                tableValidationFeedback.classList.remove("d-none");
                tableValidationFeedback.style.setProperty("display", "block", "important");
                tableValidationFeedback.scrollIntoView({ behavior: 'smooth', block: 'center' });
            }
            return;
        } else {
            if (tableValidationFeedback) {
                tableValidationFeedback.classList.add("d-none");
                tableValidationFeedback.style.setProperty("display", "none", "important");
            }
        }

        const oldHiddenInputs = createPoForm.querySelectorAll(".dynamic-po-item");
        oldHiddenInputs.forEach(el => el.remove());

        rows.forEach((row, index) => {
            const skuId = row.getAttribute("data-sku-id");
            const quantity = row.querySelector(".item-qty").textContent.trim();
            const note = row.querySelector(".item-note").textContent.trim();

            createHiddenInput(`items[${index}].skuId`, skuId);
            createHiddenInput(`items[${index}].quantity`, quantity);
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

    if (supplierDropdown) supplierDropdown.addEventListener("click", (e) => e.stopPropagation());
    if (skuDropdown) skuDropdown.addEventListener("click", (e) => e.stopPropagation());

    document.addEventListener("click", function () {
        supplierContainer.classList.remove("show");
        skuDropdownContainer.classList.remove("show");
    });
});