/**
 * manager-product-form.js
 * Logic tương tác cho trang Tạo Biến thể SKU (/manager/skus/create)
 * Bao gồm:
 *   - Hiển thị/ẩn khối thuộc tính khi chọn sản phẩm
 *   - Dropdown tìm kiếm + thêm màu sắc
 *   - Checkbox size chữ / size số với collapse toggle
 *   - Thêm size tuỳ chỉnh
 *   - Render bảng biến thể (variants) theo tổ hợp màu × size
 *   - Cập nhật row khi giá trị mặc định thay đổi
 */

document.addEventListener("DOMContentLoaded", function () {

    /* ============================================================
       DATA
       ============================================================ */
    /** Danh sách màu sắc từ database */
    let dbColors = [];
    if (typeof rawColors !== 'undefined' && Array.isArray(rawColors)) {
        dbColors = rawColors.map(c => c.name);
    } else {
        dbColors = [
            "Đen", "Trắng", "Xám", "Xanh Navy", "Đỏ", "Kem",
            "Xanh Rêu", "Xanh Mint", "Hồng", "Vàng Cát", "Nâu Tây", "Tím Than"
        ];
    }

    /** Danh sách size từ database */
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

    /** Danh sách kệ kho từ database */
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

    function cleanProductName(name) {
        if (!name) return "";
        let cleaned = name.replace(/[-_\/]/g, " ");
        return cleaned.replace(/\s+/g, " ").trim();
    }

    /** State */
    let selectedColors = [];
    let selectedSizes = [];   // tất cả size đã chọn (chữ + số + custom)
    let customSizes = [];   // size người dùng tự gõ thêm
    let skuImagesCache = {}; // Cache lưu file ảnh biến thể để không bị mất khi render lại bảng

    /* ============================================================
       DOM REFS
       ============================================================ */
    const productNameInput = document.getElementById("productName");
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
       2. KHỞI TẠO VÀ CẬP NHẬT ATTRIBUTES (LUÔN LUÔN HIỂN THỊ NẾU CÓ SP)
       ============================================================ */
    // Khởi tạo các size badges ngay lập tức
    initSizes();
    renderSelectedColors();
    renderCustomSizes();

    function updateAllSkuCodes() {
        let prefix = "PROD";
        let skuIndex = 1;

        if (typeof nextProductCode !== 'undefined' && nextProductCode !== null) {
            prefix = nextProductCode;
        }

        const rows = variantsTbody.querySelectorAll("tr");
        rows.forEach(tr => {
            const input = tr.querySelector(".sku-code-input");
            if (input) {
                const indexStr = String(skuIndex++).padStart(3, '0');
                input.value = `${prefix}-SKU${indexStr}`;
            }
        });
    }

    // Lắng nghe sự thay đổi của productName để cập nhật nhanh SKU trong bảng (Trang Product)
    if (productNameInput) {
        productNameInput.addEventListener("input", updateAllSkuCodes);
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

    // Collapse toggle cho nhóm size
    function bindCollapseToggle(toggleEl, collapseId, checkboxClass) {
        if (!toggleEl) return;
        toggleEl.addEventListener("change", function () {
            const collapseEl = document.getElementById(collapseId);
            if (!collapseEl) return;
            if (this.checked) {
                collapseEl.classList.remove("d-none");
            } else {
                collapseEl.classList.add("d-none");
                // Bỏ chọn tất cả size trong nhóm này
                collapseEl.querySelectorAll(`.${checkboxClass}`).forEach(cb => {
                    if (cb.checked) {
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

    const productSelectEl = document.getElementById('productSelect');
    if (productSelectEl) {
        productSelectEl.addEventListener('change', function () {
            const productId = this.value;
            if (productId) {
                // Chuyển hướng trang kèm tham số productId lên URL
                window.location.href = `/manager/skus/add?productId=${productId}`;
            } else {
                window.location.href = `/manager/skus/add`;
            }
        });
    }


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
        const rows = variantsTbody.querySelectorAll("tr.new-sku-row");
        rows.forEach((tr, index) => {
            const skuInput = tr.querySelector(".sku-code-input");
            const colorInput = tr.querySelector(".sku-color-id-input");
            const sizeInput = tr.querySelector(".sku-size-id-input");
            const zoneInput = tr.querySelector(".sku-zone-input");
            const imageInput = tr.querySelector(".sku-image-input");
            const initialInput = tr.querySelector(".sku-initial-input");
            const minInput = tr.querySelector(".sku-min-input");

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
        // Chỉ xóa các dòng SKU mới đang tạo, giữ lại các dòng SKU cũ đã lưu trong DB
        const newRows = variantsTbody.querySelectorAll("tr.new-sku-row");
        newRows.forEach(r => r.remove());

        if (selectedColors.length === 0 || selectedSizes.length === 0) {
            // Nếu không có màu/size nào mới được tích, và cũng không có SKU cũ nào, thì ẩn bảng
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
        const initialVal = defaultInitialStock ? defaultInitialStock.value : "0";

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

        if (typeof nextProductCode !== 'undefined' && nextProductCode !== null) {
            prefix = nextProductCode;
        }

        selectedColors.forEach(color => {
            selectedSizes.forEach(size => {
                // Kiểm tra xem tổ hợp Màu + Size này đã tồn tại trong danh sách SKU cũ chưa
                const alreadyExists = Array.from(variantsTbody.querySelectorAll("tr:not(.new-sku-row) .variant-badge"))
                    .some(badge => badge.dataset.color === color && badge.dataset.size === size);
                if (alreadyExists) return; // Nếu đã có thì bỏ qua không tạo dòng SKU mới

                const variant = `${color} / ${size}`;
                const indexStr = String(skuIndex++).padStart(3, '0');
                const skuCode = `${prefix}-SKU${indexStr}`;
                const tr = document.createElement("tr");
                tr.classList.add("new-sku-row"); // Thêm class để phân biệt với SKU cũ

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
                            <input type="hidden" class="sku-zone-input" value="${zoneVal}" required>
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

    /** Tạo mã SKU gợi ý từ tên màu + size */
    function generateSkuCode(color, size) {
        let prefix = "PROD";

        // Nếu ở trang SKU lẻ có dropdown chọn sản phẩm
        if (productSelect && productSelect.selectedIndex >= 0) {
            const opt = productSelect.options[productSelect.selectedIndex];
            if (opt && opt.dataset.code) {
                prefix = opt.dataset.code.trim().toUpperCase();
            }
        }
        // Nếu ở trang Product có ô nhập tên sản phẩm
        else if (productNameInput && productNameInput.value.trim()) {
            // Lấy chữ cái đầu của mỗi từ trong tên sản phẩm viết hoa, không dấu
            const words = productNameInput.value.trim().toUpperCase()
                .normalize("NFD").replace(/[\u0300-\u036f]/g, "") // Bỏ dấu tiếng Việt
                .replace(/[^A-Z0-9\s]/g, "") // Chỉ giữ ký tự chữ cái, số, khoảng trắng
                .split(/\s+/);
            if (words.length > 0 && words[0] !== "") {
                prefix = words.map(w => w.charAt(0)).join("").slice(0, 5);
            }
        }

        const colorSlug = color.toUpperCase()
            .normalize("NFD").replace(/[\u0300-\u036f]/g, "")
            .replace(/\s+/g, "_").replace(/[^A-Z0-9_]/g, "").slice(0, 5);
        const sizeSlug = size.replace(/\s+/g, "");
        return `${prefix}-${colorSlug}-${sizeSlug}`;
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
            // Bỏ chọn tất cả màu
            selectedColors = [];
            renderSelectedColors();

            // Bỏ chọn tất cả size checkbox
            document.querySelectorAll(".size-checkbox").forEach(cb => { cb.checked = false; });
            selectedSizes = [];
            customSizes = [];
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
        const initialInputs = variantsTbody.querySelectorAll("tr.new-sku-row .sku-initial-input");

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
        if (defaultInitialStock) {
            initialInputs.forEach(el => { el.value = defaultInitialStock.value; });
        }
    }

    if (defaultZone) defaultZone.addEventListener("change", syncDefaultsToTable);
    if (defaultMin) defaultMin.addEventListener("input", syncDefaultsToTable);
    if (defaultInitialStock) defaultInitialStock.addEventListener("input", syncDefaultsToTable);

    /* ============================================================
       XÁC NHẬN THÔNG TIN SẢN PHẨM
       ============================================================ */
    const btnConfirmProductInfo = document.getElementById("btn-confirm-product-info");
    const variantsSetupContainer = document.getElementById("variants-setup-container");

    if (btnConfirmProductInfo && variantsSetupContainer) {
        btnConfirmProductInfo.addEventListener("click", function () {
            const productNameInput = document.getElementById("productName");
            const categoryIdInput = document.getElementById("categoryId");
            const brandIdInput = document.getElementById("brandId");
            const seasonIdSelect = document.getElementById("seasonId");
            // Reset validation states
            productNameInput.classList.remove("is-invalid");
            seasonIdSelect.classList.remove("is-invalid");
            [categoryIdInput, brandIdInput].forEach(hidden => {
                const wrapper = hidden.closest(".searchable-select-wrapper");
                if (wrapper) {
                    const selectEl = wrapper.querySelector(".searchable-select-input");
                    if (selectEl) selectEl.classList.remove("is-invalid");
                }
            });
            let isValid = true;
            // 1. Validate Product Name (normalized)
            const rawName = productNameInput.value;
            const productName = cleanProductName(rawName);
            productNameInput.value = productName; // visually update
            if (!productName) {
                const feedback = productNameInput.parentElement.querySelector(".invalid-feedback");
                if (feedback) {
                    feedback.textContent = "Vui lòng nhập tên sản phẩm.";
                }
                productNameInput.classList.add("is-invalid");
                isValid = false;
            }
            // 2. Validate Category
            if (!categoryIdInput.value) {
                const categoryWrapper = categoryIdInput.closest(".searchable-select-wrapper");
                if (categoryWrapper) {
                    const categorySelectInput = categoryWrapper.querySelector(".searchable-select-input");
                    if (categorySelectInput) categorySelectInput.classList.add("is-invalid");
                }
                isValid = false;
            }
            // 3. Validate Brand
            if (!brandIdInput.value) {
                const brandWrapper = brandIdInput.closest(".searchable-select-wrapper");
                if (brandWrapper) {
                    const brandSelectInput = brandWrapper.querySelector(".searchable-select-input");
                    if (brandSelectInput) brandSelectInput.classList.add("is-invalid");
                }
                isValid = false;
            }
            // 4. Validate Season
            if (!seasonIdSelect.value) {
                seasonIdSelect.classList.add("is-invalid");
                isValid = false;
            }
            if (!isValid) {
                return;
            }

            // AJAX check duplicate combination (Name + Brand + Season)
            const checkUrl = `/manager/products/check-duplicate?name=${encodeURIComponent(productName)}&brandId=${brandIdInput.value}&seasonId=${seasonIdSelect.value}`;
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
                        // Hiển thị phần cấu hình biến thể
                        variantsSetupContainer.classList.remove("d-none");
                        variantsSetupContainer.scrollIntoView({ behavior: 'smooth' });
                    }
                })
                .catch(err => {
                    console.error("Lỗi kiểm tra trùng lặp sản phẩm:", err);
                    alert("Không thể kiểm tra trùng lặp sản phẩm lúc này. Vui lòng thử lại!");
                });
        });

        // Ẩn bảng biến thể nếu người dùng sửa lại thông tin sản phẩm
        const productNameInput = document.getElementById("productName");
        if (productNameInput) {
            productNameInput.addEventListener("input", function () {
                variantsSetupContainer.classList.add("d-none");
                productNameInput.classList.remove("is-invalid");
            });
        }
        const categoryIdInput = document.getElementById("categoryId");
        if (categoryIdInput) {
            categoryIdInput.addEventListener("change", function () {
                variantsSetupContainer.classList.add("d-none");
            });
        }
        const brandIdInput = document.getElementById("brandId");
        if (brandIdInput) {
            brandIdInput.addEventListener("change", function () {
                variantsSetupContainer.classList.add("d-none");
            });
        }
        const seasonIdSelect = document.getElementById("seasonId");
        if (seasonIdSelect) {
            seasonIdSelect.addEventListener("change", function () {
                variantsSetupContainer.classList.add("d-none");
                seasonIdSelect.classList.remove("is-invalid");
            });
        }

        /* ============================================================
           9. FORM VALIDATION
           ============================================================ */
        const skuForm = document.getElementById("sku-form");
        if (skuForm) {
            skuForm.addEventListener("submit", function (e) {
                // Chặn submit nếu chưa xác nhận tên sản phẩm
                if (variantsSetupContainer && variantsSetupContainer.classList.contains("d-none")) {
                    e.preventDefault();
                    alert("Vui lòng xác nhận thông tin sản phẩm và thiết lập biến thể trước!");
                    return;
                }

                // Kiểm tra tính hợp lệ của các searchable selects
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

                this.classList.add("was-validated");

                if (!this.checkValidity() || !isSearchableValid) {
                    e.preventDefault();
                    e.stopPropagation();
                    return;
                }
                // Kiểm tra có ít nhất 1 variant
                if (variantsTbody && variantsTbody.children.length === 0) {
                    e.preventDefault();
                    alert("Vui lòng chọn ít nhất một màu sắc và kích cỡ để tạo biến thể SKU.");
                    return;
                }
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

                let selectedText = "";

                // Thiết lập giá trị ban đầu nếu có sẵn (ví dụ khi sửa hoặc điền lại)
                if (hidden && hidden.value) {
                    const options = Array.from(wrapper.querySelectorAll(".searchable-select-option"));
                    const opt = options.find(o => o.dataset.value === hidden.value);
                    if (opt) {
                        input.value = opt.textContent.trim();
                        selectedText = input.value;
                        opt.classList.add("is-selected");
                    } else {
                        input.value = hidden.value;
                        selectedText = hidden.value;
                    }
                }

                // Hiển thị dropdown khi click/focus
                input.addEventListener("focus", function () {
                    dropdown.classList.remove("d-none");
                    filterOptions("");
                });

                // Ẩn dropdown khi click ra ngoài
                document.addEventListener("click", function (e) {
                    if (!wrapper.contains(e.target)) {
                        dropdown.classList.add("d-none");
                        // Khôi phục lại text nếu người dùng gõ linh tinh mà không chọn
                        if (!hidden.value) {
                            input.value = "";
                        } else {
                            input.value = selectedText;
                        }
                    }
                });

                // Lọc các tuỳ chọn khi gõ
                input.addEventListener("input", function () {
                    const query = this.value.trim();
                    filterOptions(query);

                    // Nếu người dùng xoá hết chữ, xoá luôn giá trị chọn
                    if (query === "") {
                        hidden.value = "";
                        selectedText = "";
                        const currentOptions = Array.from(wrapper.querySelectorAll(".searchable-select-option"));
                        currentOptions.forEach(o => o.classList.remove("is-selected"));

                        // Kích hoạt đồng bộ nếu đây là defaultZone
                        if (hidden.id === "defaultZone" && typeof syncDefaultsToTable === "function") {
                            syncDefaultsToTable();
                        }
                    }
                });

                // Lắng nghe sự kiện click chọn tuỳ chọn bằng Event Delegation (Bắt sự kiện từ container cha)
                dropdown.addEventListener("click", function (e) {
                    const opt = e.target.closest(".searchable-select-option");
                    if (!opt || opt.classList.contains("no-results-msg")) return;

                    const val = opt.dataset.value;
                    const text = opt.textContent.trim();

                    hidden.value = val;
                    input.value = text;
                    selectedText = text;

                    const currentOptions = Array.from(wrapper.querySelectorAll(".searchable-select-option"));
                    currentOptions.forEach(o => o.classList.remove("is-selected"));
                    opt.classList.add("is-selected");

                    dropdown.classList.add("d-none");
                    input.classList.remove("is-invalid");

                    // Bắn sự kiện change cho trường ẩn để kích hoạt đồng bộ (defaultZone)
                    const changeEvent = new Event("change", { bubbles: true });
                    hidden.dispatchEvent(changeEvent);
                });

                function filterOptions(query) {
                    const cleanQuery = query.toLowerCase()
                        .normalize("NFD").replace(/[\u0300-\u036f]/g, ""); // Không dấu
                    let matchCount = 0;

                    const currentOptions = Array.from(wrapper.querySelectorAll(".searchable-select-option:not(.no-results-msg)"));
                    currentOptions.forEach(opt => {
                        const optText = opt.textContent.toLowerCase()
                            .normalize("NFD").replace(/[\u0300-\u036f]/g, "");

                        if (optText.includes(cleanQuery)) {
                            opt.classList.remove("d-none");
                            matchCount++;
                        } else {
                            opt.classList.add("d-none");
                        }
                    });

                    // Xử lý thông báo không tìm thấy kết quả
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

        // Đăng ký callback toàn cục cho quick-add-category
        window.quickAddCategoryCallback = function (newCategory) {
            const categoryIdInput = document.getElementById("categoryId");
            if (!categoryIdInput) return;
            const wrapper = categoryIdInput.closest(".searchable-select-wrapper");
            if (!wrapper) return;

            const dropdown = wrapper.querySelector(".searchable-select-dropdown");

            // Tạo option mới trong dropdown (không tự động chọn mặc định theo yêu cầu)
            const opt = document.createElement("div");
            opt.className = "searchable-select-option";
            opt.setAttribute("data-value", newCategory.id);
            opt.textContent = newCategory.name;

            // Append vào dropdown (xóa no-results-msg nếu đang hiển thị)
            const noResultsMsg = dropdown.querySelector(".no-results-msg");
            if (noResultsMsg) {
                dropdown.insertBefore(opt, noResultsMsg);
                noResultsMsg.remove();
            } else {
                dropdown.appendChild(opt);
            }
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

        // Đăng ký callback toàn cục cho quick-add-brand
        window.quickAddBrandCallback = function (newBrand) {
            const brandIdInput = document.getElementById("brandId");
            if (!brandIdInput) return;
            const wrapper = brandIdInput.closest(".searchable-select-wrapper");
            if (!wrapper) return;

            const dropdown = wrapper.querySelector(".searchable-select-dropdown");

            // Tạo option mới trong dropdown
            const opt = document.createElement("div");
            opt.className = "searchable-select-option";
            opt.setAttribute("data-value", newBrand.id);
            opt.textContent = newBrand.name;

            // Append vào dropdown (xóa no-results-msg nếu đang hiển thị)
            const noResultsMsg = dropdown.querySelector(".no-results-msg");
            if (noResultsMsg) {
                dropdown.insertBefore(opt, noResultsMsg);
                noResultsMsg.remove();
            } else {
                dropdown.appendChild(opt);
            }
        };

        // Đăng ký callback toàn cục cho quick-add-season
        window.quickAddSeasonCallback = function (newSeason) {
            const seasonSelect = document.getElementById("seasonId");
            if (!seasonSelect) return;

            // Tạo option mới trong select dropdown
            const opt = document.createElement("option");
            opt.value = newSeason.id;
            opt.textContent = newSeason.name;

            seasonSelect.appendChild(opt);

            // Tự động chọn mùa vụ mới vừa thêm
            seasonSelect.value = newSeason.id;
        };
    }
});







