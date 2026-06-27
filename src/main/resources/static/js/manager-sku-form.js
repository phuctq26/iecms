/**
 * manager-sku-form.js
 * Logic tương tác cho trang Tạo Biến thể SKU (/manager/skus/add)
 */

document.addEventListener("DOMContentLoaded", function () {

    /* ============================================================
       DATA
       ============================================================ */
    let dbColors = [];
    if (typeof rawColors !== 'undefined' && Array.isArray(rawColors)) {
        dbColors = rawColors.map(c => c.name);
    } else {
        dbColors = [
            "Đen", "Trắng", "Xám", "Xanh Navy", "Đỏ", "Kem",
            "Xanh Rêu", "Xanh Mint", "Hồng", "Vàng Cát", "Nâu Tây", "Tím Than"
        ];
    }

    let letterSizes = [];
    let numberSizes = [];
    if (typeof rawSizes !== 'undefined' && Array.isArray(rawSizes)) {
        rawSizes.forEach(s => {
            if (s.type === 'LETTER') {
                letterSizes.push(s.name);
            } else if (s.type === 'NUMBER') {
                numberSizes.push(s.name);
            }
        });
    } else {
        letterSizes = ["S", "M", "L", "XL", "XXL"];
        numberSizes = ["28", "29", "30", "31", "32", "33"];
    }

    let dbZones = [];
    if (typeof rawZones !== 'undefined' && Array.isArray(rawZones)) {
        dbZones = rawZones;
    }

    function getColorId(name) {
        if (typeof rawColors !== 'undefined' && Array.isArray(rawColors)) {
            const found = rawColors.find(c => c.name.toLowerCase() === name.toLowerCase());
            return found ? found.id : null;
        }
        return null;
    }

    function getSizeId(name) {
        if (typeof rawSizes !== 'undefined' && Array.isArray(rawSizes)) {
            const found = rawSizes.find(s => s.name.toUpperCase() === name.toUpperCase());
            return found ? found.id : null;
        }
        return null;
    }

    /* ============================================================
       SIZE SORTING HELPERS (MUST BE DECLARED BEFORE initSizes())
       ============================================================ */
    const letterOrder = ["XXS", "XS", "S", "M", "L", "XL", "2XL", "XXL", "3XL", "XXXL", "4XL", "XXXXL", "5XL", "6XL"];

    function sortLetterSizes(arr) {
        return arr.sort((a, b) => {
            const indexA = letterOrder.indexOf(a.toUpperCase().replace(/\s+/g, ''));
            const indexB = letterOrder.indexOf(b.toUpperCase().replace(/\s+/g, ''));
            if (indexA !== -1 && indexB !== -1) {
                return indexA - indexB;
            }
            if (indexA !== -1) return -1;
            if (indexB !== -1) return 1;
            return a.localeCompare(b);
        });
    }

    function sortNumberSizes(arr) {
        return arr.sort((a, b) => {
            const numA = parseFloat(a);
            const numB = parseFloat(b);
            if (!isNaN(numA) && !isNaN(numB)) {
                return numA - numB;
            }
            return a.localeCompare(b);
        });
    }

    /** State */
    let selectedColors = [];
    let selectedSizes = [];   // tất cả size đã chọn (chữ + số + custom)
    let customSizes = [];   // size người dùng tự gõ thêm
    let skuImagesCache = {}; // Cache lưu file ảnh biến thể để không bị mất khi render lại bảng

    if (typeof existingColors !== 'undefined' && Array.isArray(existingColors)) {
        selectedColors = [...new Set(existingColors)];
    }
    if (typeof existingSizes !== 'undefined' && Array.isArray(existingSizes)) {
        selectedSizes = [...new Set(existingSizes)];
        existingSizes.forEach(size => {
            if (!letterSizes.includes(size) && !numberSizes.includes(size) && !customSizes.includes(size)) {
                customSizes.push(size);
            }
        });
    }

    /* ============================================================
       DOM REFS
       ============================================================ */
    const productSelect = document.getElementById("productSelect") || document.getElementById("productId");
    const attributesSection = document.getElementById("attributes-section");

    // Màu
    const colorSearchInput = document.getElementById("color-search-input");
    const colorSearchResults = document.getElementById("color-search-results");
    const selectedColorsContainer = document.getElementById("selected-colors-container");
    const btnAddCustomColor = document.getElementById("btn-add-custom-color");

    // Size
    const toggleLetter = document.getElementById("toggle-size-letter");
    const toggleNumber = document.getElementById("toggle-size-number");
    const customSizeInput = document.getElementById("custom-size-input");
    const btnAddCustomSize = document.getElementById("btn-add-custom-size");
    const customSizesContainer = document.getElementById("custom-sizes-container");

    // Bảng biến thể
    const variantsTbody = document.getElementById("variants-tbody");
    const tableContainer = document.getElementById("variants-table-container");
    const emptyState = document.getElementById("variants-empty-state");
    const btnClearAll = document.getElementById("btn-clear-all");

    // Defaults
    const defaultZone = document.getElementById("defaultZone");
    const defaultMin = document.getElementById("defaultMinThreshold");
    const defaultInitialStock = document.getElementById("defaultInitialStock");

    // Status switch
    const activeSwitch = document.getElementById("active");
    const statusLabel = document.getElementById("statusLabel");

    /* ============================================================
       1. TOGGLE SWITCH STATUS LABEL
       ============================================================ */
    function updateStatusLabel() {
        if (!activeSwitch || !statusLabel) return;
        if (activeSwitch.checked) {
            statusLabel.textContent = "Đang hoạt động";
            statusLabel.className = "status-switch-label is-active";
        } else {
            statusLabel.textContent = "Tạm khóa";
            statusLabel.className = "status-switch-label is-locked";
        }
    }
    if (activeSwitch) {
        activeSwitch.addEventListener("change", updateStatusLabel);
        updateStatusLabel();
    }

    /* ============================================================
       2. KHỞI TẠO VÀ CẬP NHẬT ATTRIBUTES
       ============================================================ */
    initSizes();
    renderSelectedColors();
    renderCustomSizes();

    function updateAllSkuCodes() {
        let prefix = "PROD";
        let skuIndex = 1;

        if (productSelect) {
            // Lấy mã code trực tiếp từ thuộc tính data-code của hidden input hoặc option được chọn
            const selectedOption = productSelect.options ? productSelect.options[productSelect.selectedIndex] : null;
            const code = (selectedOption && selectedOption.dataset.code) || productSelect.dataset.code || productSelect.getAttribute("data-code");
            if (code) {
                prefix = code.trim().toUpperCase();
            }
            const productId = productSelect.value; // Lấy ra ID sản phẩm hiện tại (ví dụ: "12")
            console.log("[JS-SKU] updateAllSkuCodes - Product ID:", productId);
            console.log("[JS-SKU] updateAllSkuCodes - skuCounts object:", typeof skuCounts !== 'undefined' ? skuCounts : 'undefined');
            if (typeof skuCounts !== 'undefined' && skuCounts[productId] !== undefined) {
                skuIndex = parseInt(skuCounts[productId]) + 1;
            }
            console.log("[JS-SKU] updateAllSkuCodes - Target start index:", skuIndex);
        }

        const rows = variantsTbody.querySelectorAll("tr.new-sku-row");
        rows.forEach(tr => {
            const input = tr.querySelector(".sku-code-input");
            if (input) {
                const indexStr = String(skuIndex++).padStart(3, '0');
                input.value = `${prefix}-SKU${indexStr}`;
            }
        });
    }

    // Lắng nghe sự thay đổi của productSelect
    if (productSelect) {
        productSelect.addEventListener("change", function () {
            if (this.value) {
                window.location.href = `/manager/skus/add?productId=${this.value}`;
            } else {
                window.location.href = `/manager/skus/add`;
            }
        });
        if (productSelect.value && attributesSection) {
            attributesSection.classList.remove("d-none");
        }
    }

    /* ============================================================
       3. COLOR SEARCH DROPDOWN
       ============================================================ */
    if (colorSearchInput) {
        colorSearchInput.addEventListener("focus", showColorSuggestions);
        colorSearchInput.addEventListener("input", showColorSuggestions);
        colorSearchInput.addEventListener("keypress", function (e) {
            if (e.key === "Enter") { e.preventDefault(); addNewColor(); }
        });
    }

    document.addEventListener("click", function (e) {
        if (!colorSearchInput) return;
        if (!colorSearchInput.contains(e.target) && !colorSearchResults.contains(e.target)) {
            colorSearchResults.classList.add("d-none");
        }
    });

    function showColorSuggestions() {
        const query = colorSearchInput.value.trim().toLowerCase();
        colorSearchResults.innerHTML = "";

        const filtered = dbColors.filter(c =>
            c.toLowerCase().includes(query) && !selectedColors.includes(c)
        );

        if (filtered.length === 0) {
            colorSearchResults.innerHTML = `<div class="empty-msg">Không tìm thấy. Bấm "Thêm mới" để tạo màu mới.</div>`;
        } else {
            filtered.forEach(color => {
                const item = document.createElement("div");
                item.className = "color-search-result-item";
                item.textContent = color;
                item.addEventListener("click", function () {
                    selectColor(color);
                    colorSearchInput.value = "";
                    colorSearchResults.classList.add("d-none");
                });
                colorSearchResults.appendChild(item);
            });
        }
        colorSearchResults.classList.remove("d-none");
    }

    function selectColor(color) {
        if (selectedColors.includes(color)) return;
        selectedColors.push(color);
        renderSelectedColors();
        triggerGeneration();
    }

    function renderSelectedColors() {
        if (!selectedColorsContainer) return;
        selectedColorsContainer.innerHTML = "";
        selectedColors.forEach(color => {
            const isExisting = typeof existingColors !== 'undefined' && existingColors.includes(color);
            const tag = document.createElement("span");
            tag.className = "selected-color-tag";
            tag.innerHTML = `
                ${color}
                ${isExisting ? '' : `
                <button type="button" class="tag-remove" aria-label="Bỏ chọn màu ${color}">
                    <i class="bi bi-x-circle-fill"></i>
                </button>
                `}
            `;
            if (!isExisting) {
                tag.querySelector(".tag-remove").addEventListener("click", function () {
                    selectedColors = selectedColors.filter(c => c !== color);
                    renderSelectedColors();
                    triggerGeneration();
                });
            }
            selectedColorsContainer.appendChild(tag);
        });
    }

    if (btnAddCustomColor) {
        btnAddCustomColor.addEventListener("click", addNewColor);
    }

    function addNewColor() {
        const val = colorSearchInput.value.trim();
        if (!val) return;
        const existing = dbColors.findIndex(c => c.toLowerCase() === val.toLowerCase());
        let finalColor = val;
        if (existing === -1) {
            dbColors.push(val);
        } else {
            finalColor = dbColors[existing];
        }
        selectColor(finalColor);
        colorSearchInput.value = "";
        colorSearchResults.classList.add("d-none");
    }

    /* ============================================================
       4. SIZE CHECKBOXES — INIT & TOGGLE
       ============================================================ */
    function initSizes() {
        const letterContainer = document.getElementById("letter-sizes-container");
        const numberContainer = document.getElementById("number-sizes-container");

        if (letterContainer) {
            letterContainer.innerHTML = "";
            sortLetterSizes(letterSizes);
            letterSizes.forEach((size, idx) => createSizeBadge(size, `sz-letter-${idx}`, letterContainer));
        }

        if (numberContainer) {
            numberContainer.innerHTML = "";
            sortNumberSizes(numberSizes);
            numberSizes.forEach((size, idx) => createSizeBadge(size, `sz-number-${idx}`, numberContainer));
        }
    }

    function createSizeBadge(size, id, container, isChecked = false) {
        const isExisting = typeof existingSizes !== 'undefined' && existingSizes.includes(size);
        const checkbox = document.createElement("input");
        checkbox.type = "checkbox";
        checkbox.className = "size-checkbox";
        checkbox.id = id;
        checkbox.value = size;
        checkbox.checked = isChecked || isExisting || (typeof selectedSizes !== 'undefined' && selectedSizes.includes(size));
        if (isExisting) {
            checkbox.disabled = true;
        }

        const label = document.createElement("label");
        label.className = "size-badge-label";
        label.htmlFor = id;
        label.textContent = size;

        checkbox.addEventListener("change", function () {
            if (this.checked) {
                if (!selectedSizes.includes(size)) selectedSizes.push(size);
            } else {
                selectedSizes = selectedSizes.filter(s => s !== size);
            }
            triggerGeneration();
        });

        container.appendChild(checkbox);
        container.appendChild(label);
    }

    function bindCollapseToggle(toggleEl, collapseId, checkboxClass) {
        if (!toggleEl) return;
        toggleEl.addEventListener("change", function () {
            const collapseEl = document.getElementById(collapseId);
            if (!collapseEl) return;
            if (this.checked) {
                collapseEl.classList.remove("d-none");
            } else {
                collapseEl.classList.add("d-none");
                collapseEl.querySelectorAll(`.${checkboxClass}`).forEach(cb => {
                    if (cb.checked && !cb.disabled) {
                        cb.checked = false;
                        selectedSizes = selectedSizes.filter(s => s !== cb.value);
                    }
                });
                triggerGeneration();
            }
        });
    }

    bindCollapseToggle(toggleLetter, "collapse-size-letter", "size-checkbox");
    bindCollapseToggle(toggleNumber, "collapse-size-number", "size-checkbox");

    /* ============================================================
       5. CUSTOM SIZE
       ============================================================ */
    if (btnAddCustomSize) {
        btnAddCustomSize.addEventListener("click", addCustomSize);
    }
    if (customSizeInput) {
        customSizeInput.addEventListener("keypress", function (e) {
            if (e.key === "Enter") { e.preventDefault(); addCustomSize(); }
        });
    }

    function addCustomSize() {
        const val = customSizeInput.value.trim().toUpperCase();
        if (!val) return;
        if (customSizes.includes(val) || selectedSizes.includes(val)) {
            customSizeInput.value = "";
            return;
        }
        customSizes.push(val);
        selectedSizes.push(val);
        renderCustomSizes();
        triggerGeneration();
        customSizeInput.value = "";
    }

    function renderCustomSizes() {
        if (!customSizesContainer) return;
        customSizesContainer.innerHTML = "";
        customSizes.forEach(size => {
            const isExisting = typeof existingSizes !== 'undefined' && existingSizes.includes(size);
            const tag = document.createElement("span");
            tag.className = "custom-size-tag";
            tag.innerHTML = `
                ${size}
                ${isExisting ? '' : `
                <button type="button" class="tag-remove" aria-label="Xóa size ${size}">
                    <i class="bi bi-x-circle-fill"></i>
                </button>
                `}
            `;
            if (!isExisting) {
                tag.querySelector(".tag-remove").addEventListener("click", function () {
                    customSizes = customSizes.filter(s => s !== size);
                    selectedSizes = selectedSizes.filter(s => s !== size);
                    renderCustomSizes();
                    triggerGeneration();
                });
            }
            customSizesContainer.appendChild(tag);
        });
    }

    /* ============================================================
       6. VARIANTS TABLE GENERATION & REINDEXING
       ============================================================ */
    function reindexRows() {
        const rows = variantsTbody.querySelectorAll("tr");
        rows.forEach((tr, index) => {
            const idInput = tr.querySelector(".sku-id-input");
            const skuInput = tr.querySelector(".sku-code-input");
            const colorInput = tr.querySelector(".sku-color-id-input");
            const sizeInput = tr.querySelector(".sku-size-id-input");
            const zoneInput = tr.querySelector(".sku-zone-input");
            const imageInput = tr.querySelector(".sku-image-input");
            const initialInput = tr.querySelector(".sku-initial-input");
            const minInput = tr.querySelector(".sku-min-input");

            if (idInput) idInput.name = `skus[${index}].id`;
            if (skuInput) skuInput.name = `skus[${index}].code`;
            if (colorInput) colorInput.name = `skus[${index}].colorId`;
            if (sizeInput) sizeInput.name = `skus[${index}].sizeId`;
            if (zoneInput) zoneInput.name = `skus[${index}].zoneCode`;
            if (imageInput) imageInput.name = `skus[${index}].imageFile`;
            if (initialInput) initialInput.name = `skus[${index}].initialStock`;
            if (minInput) minInput.name = `skus[${index}].minThreshold`;
        });
    }

    function triggerGeneration() {
        const newRows = variantsTbody.querySelectorAll("tr.new-sku-row");
        newRows.forEach(r => r.remove());

        if (selectedColors.length === 0 || selectedSizes.length === 0) {
            const hasExisting = variantsTbody.querySelector("tr:not(.new-sku-row)") !== null;
            if (!hasExisting) {
                tableContainer.classList.add("d-none");
                emptyState.classList.remove("d-none");
            }
            if (btnClearAll) btnClearAll.classList.add("d-none");
            return;
        }

        tableContainer.classList.remove("d-none");
        emptyState.classList.add("d-none");
        if (btnClearAll) btnClearAll.classList.remove("d-none");

        const zoneVal = defaultZone ? defaultZone.value : "";
        const minVal = defaultMin ? defaultMin.value : "10";

        let zoneOptionsHtml = "";
        if (typeof rawZones !== "undefined" && Array.isArray(rawZones)) {
            rawZones.forEach(z => {
                zoneOptionsHtml += `<div class="searchable-select-option" data-value="${z.name}">${z.name}</div>`;
            });
        }

        let zoneText = zoneVal;
        if (typeof rawZones !== "undefined" && Array.isArray(rawZones)) {
            const foundZone = rawZones.find(z => z.name === zoneVal);
            if (foundZone) {
                zoneText = foundZone.name;
            }
        }

        let prefix = "PROD";
        let skuIndex = 1;

        if (productSelect) {
            // Lấy mã code trực tiếp từ thuộc tính data-code của hidden input
            const code = productSelect.dataset.code || productSelect.getAttribute("data-code");
            if (code) {
                prefix = code.trim().toUpperCase();
            }
            const productId = productSelect.value;
            console.log("[JS-SKU] triggerGeneration - Product ID:", productId);
            console.log("[JS-SKU] triggerGeneration - skuCounts object:", typeof skuCounts !== 'undefined' ? skuCounts : 'undefined');
            if (typeof skuCounts !== 'undefined' && skuCounts[productId] !== undefined) {
                skuIndex = parseInt(skuCounts[productId]) + 1;
            }
            console.log("[JS-SKU] triggerGeneration - Target start index:", skuIndex);
        }

        selectedColors.forEach(color => {
            selectedSizes.forEach(size => {
                const alreadyExists = Array.from(variantsTbody.querySelectorAll("tr:not(.new-sku-row) .variant-badge"))
                    .some(badge => badge.dataset.color === color && badge.dataset.size === size);
                if (alreadyExists) return;

                const variant = `${color} / ${size}`;
                const indexStr = String(skuIndex++).padStart(3, '0');
                const skuCode = `${prefix}-SKU${indexStr}`;
                const tr = document.createElement("tr");
                tr.classList.add("new-sku-row");

                tr.innerHTML = `
                    <td>
                        <input type="hidden" class="sku-color-id-input" value="${getColorId(color) || ''}">
                        <input type="hidden" class="sku-size-id-input" value="${getSizeId(size) || ''}">
                        <span class="variant-badge" data-color="${color}" data-size="${size}">
                            <i class="bi bi-tag-fill me-1"></i>${variant}
                        </span>
                    </td>
                    <td>
                        <input type="text" class="form-control sku-code-input"
                               value="${skuCode}"
                               placeholder="Mã SKU..." required readonly>
                    </td>
                    <td>
                        <div class="searchable-select-wrapper" style="min-width: 140px;">
                            <input type="text" class="form-control searchable-select-input sku-zone-text-input"
                                   value="${zoneText}" placeholder="Kệ..." autocomplete="off">
                            <input type="hidden" class="sku-zone-input" value="${zoneVal}">
                            <div class="searchable-select-dropdown d-none">
                                ${zoneOptionsHtml}
                            </div>
                        </div>
                    </td>
                    <td>
                        <input type="file" class="form-control sku-image-input"
                               accept="image/*" style="font-size: 0.72rem; padding: 4px 6px;">
                    </td>
                    <td>
                        <input type="number" class="form-control sku-min-input"
                               min="0" value="${minVal}">
                    </td>
                    <td class="text-center">
                        <button type="button" class="btn-row-delete" title="Xóa biến thể này">
                            <i class="bi bi-trash"></i>
                        </button>
                    </td>
                `;

                const fileInput = tr.querySelector(".sku-image-input");

                // Phục hồi file từ cache nếu có
                const cachedFile = skuImagesCache[`${color}_${size}`];
                if (cachedFile) {
                    const dataTransfer = new DataTransfer();
                    dataTransfer.items.add(cachedFile);
                    fileInput.files = dataTransfer.files;
                }

                // Lắng nghe sự thay đổi file để cập nhật cache
                fileInput.addEventListener("change", function () {
                    if (this.files && this.files[0]) {
                        skuImagesCache[`${color}_${size}`] = this.files[0];
                    } else {
                        delete skuImagesCache[`${color}_${size}`];
                    }
                });

                tr.querySelector(".btn-row-delete").addEventListener("click", function () {
                    tr.remove();
                    delete skuImagesCache[`${color}_${size}`];
                    syncTableStateToSelection();
                    updateClearAllVisibility();
                    reindexRows();
                    updateAllSkuCodes();
                });

                variantsTbody.appendChild(tr);
            });
        });

        initSearchableSelects();
        reindexRows();
    }

    function syncTableStateToSelection() {
        const remainingRows = Array.from(variantsTbody.querySelectorAll("tr"));
        const activeColors = new Set();
        const activeSizes = new Set();

        remainingRows.forEach(row => {
            const badge = row.querySelector(".variant-badge");
            if (badge) {
                const color = badge.dataset.color;
                const size = badge.dataset.size;
                if (color) activeColors.add(color);
                if (size) activeSizes.add(size);
            }
        });

        selectedColors = selectedColors.filter(color => {
            const isExisting = typeof existingColors !== 'undefined' && existingColors.includes(color);
            return isExisting || activeColors.has(color);
        });
        renderSelectedColors();

        document.querySelectorAll(".size-checkbox").forEach(cb => {
            if (!cb.disabled && !activeSizes.has(cb.value)) {
                cb.checked = false;
            }
        });

        selectedSizes = selectedSizes.filter(size => {
            const isExisting = typeof existingSizes !== 'undefined' && existingSizes.includes(size);
            return isExisting || activeSizes.has(size);
        });

        customSizes = customSizes.filter(size => {
            const isExisting = typeof existingSizes !== 'undefined' && existingSizes.includes(size);
            return isExisting || activeSizes.has(size);
        });
        renderCustomSizes();
    }

    function updateClearAllVisibility() {
        if (!btnClearAll) return;
        if (variantsTbody.children.length === 0) {
            btnClearAll.classList.add("d-none");
            tableContainer.classList.add("d-none");
            emptyState.classList.remove("d-none");
        }
    }

    /* ============================================================
       7. CLEAR ALL
       ============================================================ */
    if (btnClearAll) {
        btnClearAll.addEventListener("click", function () {
            selectedColors = typeof existingColors !== 'undefined' ? [...new Set(existingColors)] : [];
            renderSelectedColors();

            document.querySelectorAll(".size-checkbox").forEach(cb => {
                if (!cb.disabled) cb.checked = false;
            });
            selectedSizes = typeof existingSizes !== 'undefined' ? [...new Set(existingSizes)] : [];
            customSizes = [];
            if (typeof existingSizes !== 'undefined') {
                existingSizes.forEach(size => {
                    if (!letterSizes.includes(size) && !numberSizes.includes(size) && !customSizes.includes(size)) {
                        customSizes.push(size);
                    }
                });
            }
            renderCustomSizes();
            skuImagesCache = {}; // Xóa cache ảnh
            triggerGeneration();
        });
    }

    /* ============================================================
       8. CẬP NHẬT DEFAULT KHI THAY ĐỔI
       ============================================================ */
    function syncDefaultsToTable() {
        const minInputs = variantsTbody.querySelectorAll("tr.new-sku-row .sku-min-input");

        if (defaultZone) {
            const defaultZoneVal = defaultZone.value;
            let defaultZoneText = "";
            const defaultZoneWrapper = defaultZone.closest(".searchable-select-wrapper");
            if (defaultZoneWrapper) {
                const defaultZoneInput = defaultZoneWrapper.querySelector(".searchable-select-input");
                if (defaultZoneInput) {
                    defaultZoneText = defaultZoneInput.value;
                }
            }

            const rows = variantsTbody.querySelectorAll("tr.new-sku-row");
            rows.forEach(tr => {
                const hiddenInput = tr.querySelector(".sku-zone-input");
                const textInput = tr.querySelector(".sku-zone-text-input");
                const wrapper = tr.querySelector(".searchable-select-wrapper");
                if (hiddenInput && textInput && wrapper) {
                    hiddenInput.value = defaultZoneVal;
                    textInput.value = defaultZoneText;

                    const options = wrapper.querySelectorAll(".searchable-select-option");
                    options.forEach(opt => {
                        if (opt.dataset.value === defaultZoneVal) {
                            opt.classList.add("is-selected");
                        } else {
                            opt.classList.remove("is-selected");
                        }
                    });
                }
            });
        }
        if (defaultMin) {
            minInputs.forEach(el => { el.value = defaultMin.value; });
        }
    }

    if (defaultZone) defaultZone.addEventListener("change", syncDefaultsToTable);
    if (defaultMin) defaultMin.addEventListener("input", syncDefaultsToTable);

    /* ============================================================
       9. FORM VALIDATION
       ============================================================ */
    const skuForm = document.getElementById("sku-form");
    if (skuForm) {
        skuForm.addEventListener("submit", function (e) {
            let isSearchableValid = true;
            const requiredHiddens = this.querySelectorAll(".searchable-select-wrapper input[type='hidden'][required]");
            requiredHiddens.forEach(hidden => {
                if (!hidden.value) {
                    const wrapper = hidden.closest(".searchable-select-wrapper");
                    if (wrapper) {
                        const input = wrapper.querySelector(".searchable-select-input");
                        if (input) input.classList.add("is-invalid");
                    }
                    isSearchableValid = false;
                }
            });

            if (!this.checkValidity() || !isSearchableValid) {
                e.preventDefault();
                e.stopPropagation();
            }

            // Kiểm tra có ít nhất 1 variant mới để lưu
            const newRowsCount = variantsTbody ? variantsTbody.querySelectorAll("tr.new-sku-row").length : 0;
            if (newRowsCount === 0) {
                e.preventDefault();
                alert("Vui lòng chọn ít nhất một màu sắc và kích cỡ mới để tạo biến thể SKU.");
                return;
            }
            this.classList.add("was-validated");
        });
    }

    /* ============================================================
       10. SEARCHABLE SELECT COMPONENT
       ============================================================ */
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

            input.addEventListener("focus", function () {
                dropdown.classList.remove("d-none");
                filterOptions("");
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
    reindexRows();

    const toasts = document.querySelectorAll(".toast-custom");
    toasts.forEach(toast => {
        setTimeout(() => {
            if (document.getElementById(toast.id)) {
                closeToast(toast.id);
            }
        }, 8000);
    });

    // Đăng ký callback toàn cục cho quick-add-size.js gọi khi lưu size mới thành công
    window.quickAddSizeCallback = function (newSize) {
        // Cập nhật danh sách rawSizes để tìm đúng ID khi sinh SKU
        if (typeof rawSizes !== 'undefined' && Array.isArray(rawSizes)) {
            if (!rawSizes.some(s => s.id === newSize.id)) {
                rawSizes.push(newSize);
            }
        }

        if (newSize.type === 'LETTER') {
            if (!letterSizes.includes(newSize.name)) {
                letterSizes.push(newSize.name);
            }
        } else if (newSize.type === 'NUMBER') {
            if (!numberSizes.includes(newSize.name)) {
                numberSizes.push(newSize.name);
            }
        }

        if (!selectedSizes.includes(newSize.name)) {
            selectedSizes.push(newSize.name);
        }

        initSizes();
        triggerGeneration();
    };
    // Đăng ký callback toàn cục cho quick-add-color.js
    window.quickAddColorCallback = function (newColor) {
        if (typeof rawColors !== 'undefined' && Array.isArray(rawColors)) {
            if (!rawColors.some(c => c.id === newColor.id)) {
                rawColors.push(newColor);
                dbColors.push(newColor.name); // Cập nhật danh sách autocomplete
            }
        }
        selectColor(newColor.name); // Tự động chọn màu mới
    };
    // Đăng ký callback toàn cục cho quick-add-zone
    window.quickAddZoneCallback = function (newZone) {
        // Cập nhật danh sách rawZones để khi sinh SKU mới hoặc click chọn kệ kho, kệ kho mới vẫn hiển thị gợi ý
        if (typeof rawZones !== 'undefined' && Array.isArray(rawZones)) {
            if (!rawZones.some(z => z.name === newZone.name)) {
                rawZones.push(newZone);
            }
        }

        const defaultZoneInput = document.getElementById("defaultZone");
        if (!defaultZoneInput) return;
        const wrapper = defaultZoneInput.closest(".searchable-select-wrapper");
        if (!wrapper) return;

        const dropdown = wrapper.querySelector(".searchable-select-dropdown");

        // Tạo option mới trong dropdown (không tự động chọn mặc định theo yêu cầu)
        const opt = document.createElement("div");
        opt.className = "searchable-select-option";
        opt.setAttribute("data-value", newZone.name);
        opt.textContent = newZone.name;

        // Append vào dropdown (xóa no-results-msg nếu đang hiển thị)
        const noResultsMsg = dropdown.querySelector(".no-results-msg");
        if (noResultsMsg) {
            dropdown.insertBefore(opt, noResultsMsg);
            noResultsMsg.remove();
        } else {
            dropdown.appendChild(opt);
        }
    };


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
