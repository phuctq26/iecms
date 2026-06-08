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
    /** Danh sách màu gốc (giả lập DB) */
    let dbColors = [
        "Đen", "Trắng", "Xám", "Xanh Navy", "Đỏ", "Kem",
        "Xanh Rêu", "Xanh Mint", "Hồng", "Vàng Cát", "Nâu Tây", "Tím Than"
    ];

    const letterSizes = ["S", "M", "L", "XL", "XXL"];
    const numberSizes = ["28", "29", "30", "31", "32", "33"];

    /** State */
    let selectedColors  = [];
    let selectedSizes   = [];   // tất cả size đã chọn (chữ + số + custom)
    let customSizes     = [];   // size người dùng tự gõ thêm

    /* ============================================================
       DOM REFS
       ============================================================ */
    const productSelect         = document.getElementById("productId");
    const attributesSection     = document.getElementById("attributes-section");

    // Màu
    const colorSearchInput      = document.getElementById("color-search-input");
    const colorSearchResults    = document.getElementById("color-search-results");
    const selectedColorsContainer = document.getElementById("selected-colors-container");
    const btnAddCustomColor     = document.getElementById("btn-add-custom-color");

    // Size
    const toggleLetter          = document.getElementById("toggle-size-letter");
    const toggleNumber          = document.getElementById("toggle-size-number");
    const customSizeInput       = document.getElementById("custom-size-input");
    const btnAddCustomSize      = document.getElementById("btn-add-custom-size");
    const customSizesContainer  = document.getElementById("custom-sizes-container");

    // Bảng biến thể
    const variantsTbody         = document.getElementById("variants-tbody");
    const tableContainer        = document.getElementById("variants-table-container");
    const emptyState            = document.getElementById("variants-empty-state");
    const btnClearAll           = document.getElementById("btn-clear-all");

    // Defaults
    const defaultZone           = document.getElementById("defaultZone");
    const defaultMin            = document.getElementById("defaultMinThreshold");
    const defaultInitialStock   = document.getElementById("defaultInitialStock");

    // Status switch
    const activeSwitch          = document.getElementById("active");
    const statusLabel           = document.getElementById("statusLabel");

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
       2. HIỂN THỊ ATTRIBUTES KHI CHỌN SẢN PHẨM
       ============================================================ */
    if (productSelect) {
        productSelect.addEventListener("change", function () {
            if (this.value) {
                attributesSection.classList.remove("d-none");
                initSizes();
            } else {
                attributesSection.classList.add("d-none");
                // Reset state
                selectedColors = [];
                selectedSizes  = [];
                customSizes    = [];
                renderSelectedColors();
                triggerGeneration();
            }
        });
    }

    /* ============================================================
       3. COLOR SEARCH DROPDOWN
       ============================================================ */
    if (colorSearchInput) {
        colorSearchInput.addEventListener("focus",  showColorSuggestions);
        colorSearchInput.addEventListener("input",  showColorSuggestions);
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
            const tag = document.createElement("span");
            tag.className = "selected-color-tag";
            tag.innerHTML = `
                ${color}
                <button type="button" class="tag-remove" aria-label="Bỏ chọn màu ${color}">
                    <i class="bi bi-x-circle-fill"></i>
                </button>
            `;
            tag.querySelector(".tag-remove").addEventListener("click", function () {
                selectedColors = selectedColors.filter(c => c !== color);
                renderSelectedColors();
                triggerGeneration();
            });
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

        letterContainer.innerHTML = "";
        letterSizes.forEach((size, idx) => createSizeBadge(size, `sz-letter-${idx}`, letterContainer));

        numberContainer.innerHTML = "";
        numberSizes.forEach((size, idx) => createSizeBadge(size, `sz-number-${idx}`, numberContainer));
    }

    function createSizeBadge(size, id, container, isChecked = false) {
        const checkbox = document.createElement("input");
        checkbox.type = "checkbox";
        checkbox.className = "size-checkbox";
        checkbox.id = id;
        checkbox.value = size;
        checkbox.checked = isChecked;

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
            const tag = document.createElement("span");
            tag.className = "custom-size-tag";
            tag.innerHTML = `
                ${size}
                <button type="button" class="tag-remove" aria-label="Xóa size ${size}">
                    <i class="bi bi-x-circle-fill"></i>
                </button>
            `;
            tag.querySelector(".tag-remove").addEventListener("click", function () {
                customSizes = customSizes.filter(s => s !== size);
                selectedSizes = selectedSizes.filter(s => s !== size);
                renderCustomSizes();
                triggerGeneration();
            });
            customSizesContainer.appendChild(tag);
        });
    }

    /* ============================================================
       6. VARIANTS TABLE GENERATION
       ============================================================ */
    function triggerGeneration() {
        variantsTbody.innerHTML = "";

        if (selectedColors.length === 0 || selectedSizes.length === 0) {
            tableContainer.classList.add("d-none");
            emptyState.classList.remove("d-none");
            if (btnClearAll) btnClearAll.classList.add("d-none");
            return;
        }

        tableContainer.classList.remove("d-none");
        emptyState.classList.add("d-none");
        if (btnClearAll) btnClearAll.classList.remove("d-none");

        const zoneVal       = defaultZone ? defaultZone.value : "";
        const minVal        = defaultMin  ? defaultMin.value  : "10";
        const initialVal    = defaultInitialStock ? defaultInitialStock.value : "0";

        selectedColors.forEach(color => {
            selectedSizes.forEach(size => {
                const variant  = `${color} / ${size}`;
                const skuCode  = generateSkuCode(color, size);
                const tr       = document.createElement("tr");

                tr.innerHTML = `
                    <td><span class="variant-badge"><i class="bi bi-tag-fill me-1"></i>${variant}</span></td>
                    <td>
                        <input type="text" class="form-control sku-code-input"
                               name="skuCode" value="${skuCode}"
                               placeholder="Mã SKU..." required>
                    </td>
                    <td>
                        <input type="number" class="form-control"
                               name="costPrice" min="0" value="" placeholder="0">
                    </td>
                    <td>
                        <input type="number" class="form-control"
                               name="sellPrice" min="0" value="" placeholder="0">
                    </td>
                    <td>
                        <input type="text" class="form-control"
                               name="zone" value="${zoneVal}" placeholder="Kệ kho">
                    </td>
                    <td>
                        <input type="number" class="form-control"
                               name="initialStock" min="0" value="${initialVal}">
                    </td>
                    <td>
                        <input type="number" class="form-control"
                               name="minThreshold" min="0" value="${minVal}">
                    </td>
                    <td class="text-center">
                        <button type="button" class="btn-row-delete" title="Xóa biến thể này">
                            <i class="bi bi-trash"></i>
                        </button>
                    </td>
                `;

                tr.querySelector(".btn-row-delete").addEventListener("click", function () {
                    tr.remove();
                    updateClearAllVisibility();
                });

                variantsTbody.appendChild(tr);
            });
        });
    }

    /** Tạo mã SKU gợi ý từ tên màu + size */
    function generateSkuCode(color, size) {
        const productOpt = productSelect ? productSelect.options[productSelect.selectedIndex] : null;
        const productCode = productOpt ? (productOpt.dataset.code || "PROD") : "PROD";
        const colorSlug = color.toUpperCase()
            .normalize("NFD").replace(/[\u0300-\u036f]/g, "")
            .replace(/\s+/g, "_").replace(/[^A-Z0-9_]/g, "").slice(0, 5);
        const sizeSlug = size.replace(/\s+/g, "");
        return `${productCode}-${colorSlug}-${sizeSlug}`;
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

            triggerGeneration();
        });
    }

    /* ============================================================
       8. CẬP NHẬT DEFAULT KHI THAY ĐỔI
       ============================================================ */
    function syncDefaultsToTable() {
        const zoneInputs    = variantsTbody.querySelectorAll("input[name='zone']");
        const minInputs     = variantsTbody.querySelectorAll("input[name='minThreshold']");
        const initialInputs = variantsTbody.querySelectorAll("input[name='initialStock']");

        if (defaultZone) {
            zoneInputs.forEach(el => { el.value = defaultZone.value; });
        }
        if (defaultMin) {
            minInputs.forEach(el => { el.value = defaultMin.value; });
        }
        if (defaultInitialStock) {
            initialInputs.forEach(el => { el.value = defaultInitialStock.value; });
        }
    }

    if (defaultZone)         defaultZone.addEventListener("change", syncDefaultsToTable);
    if (defaultMin)          defaultMin.addEventListener("input",  syncDefaultsToTable);
    if (defaultInitialStock) defaultInitialStock.addEventListener("input", syncDefaultsToTable);

    /* ============================================================
       9. FORM VALIDATION
       ============================================================ */
    const skuForm = document.getElementById("sku-form");
    if (skuForm) {
        skuForm.addEventListener("submit", function (e) {
            if (!this.checkValidity()) {
                e.preventDefault();
                e.stopPropagation();
            }
            // Kiểm tra có ít nhất 1 variant
            if (variantsTbody && variantsTbody.children.length === 0) {
                e.preventDefault();
                alert("Vui lòng chọn ít nhất một màu sắc và kích cỡ để tạo biến thể SKU.");
                return;
            }
            this.classList.add("was-validated");
        });
    }

});
