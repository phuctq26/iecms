/**
 * manager-check-edit.js
 * Xử lý chỉnh sửa phiếu kiểm kê từ các dữ liệu cũ đã nạp sẵn
 */

// ─────────────────────────────────────────────
// 1. STATE & INITIALIZATION
// ─────────────────────────────────────────────
const stepConfigCheck = document.getElementById('stepConfigCheck');
const notesInput = document.getElementById('notesInput');
const btnSaveCheck = document.getElementById('btnSaveCheck');
const btnDeleteCheck = document.getElementById('btnDeleteCheck');

// State đọc từ thẻ #checkEditConfig (Không phụ thuộc script inline)
const editConfigEl = document.getElementById('checkEditConfig');
let serverCheckCode = '';
let serverCheckType = '';
let serverNotes = '';
let serverSelectedZones = [];
let serverSelectedProducts = [];
let serverSelectedSkus = [];

if (editConfigEl) {
    serverCheckCode = editConfigEl.getAttribute('data-check-code') || '';
    serverCheckType = editConfigEl.getAttribute('data-check-type') || '';
    serverNotes = editConfigEl.getAttribute('data-notes') || '';
    try { serverSelectedZones = JSON.parse(editConfigEl.getAttribute('data-zones') || '[]'); } catch(e){}
    try { serverSelectedProducts = JSON.parse(editConfigEl.getAttribute('data-products') || '[]'); } catch(e){}
    try { serverSelectedSkus = JSON.parse(editConfigEl.getAttribute('data-skus') || '[]'); } catch(e){}
}

let periodicScopes = []; // PERIODIC scopes
let selectedProductIds = new Set(); // CATEGORY products
let selectedSkuIds = new Set(); // AD_HOC SKU ids
let selectedSkusMap = new Map(); // AD_HOC selected SKUs map

let allProducts = [];
let activeProductSkus = [];
let activeProductId = null;
let funnelListenerAttached = false;

// Khởi chạy khi DOM sẵn sàng
document.addEventListener('DOMContentLoaded', () => {
    // 1. Đồng bộ notes
    if (notesInput) notesInput.value = serverNotes || '';

    // 2. Hiển thị đúng panel tương ứng với hình thức kiểm kê
    showPanel(serverCheckType);

    // 3. Khởi tạo dữ liệu đã chọn từ server
    if (serverCheckType === 'PERIODIC') {
        periodicScopes = (serverSelectedZones || []).map(z => ({
            id: z.id,
            name: z.name,
            levelLabel: z.levelLabel,
            path: z.path,
            skuCount: z.skuCount !== undefined ? z.skuCount : undefined
        }));
        renderPeriodicScopeTable();

        // Tự động tải ước tính SKU cho các phạm vi đã có sẵn từ server
        periodicScopes.forEach(async (scope) => {
            if (scope.skuCount === undefined) {
                try {
                    const res = await fetch(`/manager/inventorycheck/api/locations/scope-summary?locationId=${scope.id}`);
                    if (res.ok) {
                        const data = await res.json();
                        scope.skuCount = data.skuCount || 0;
                        renderPeriodicScopeTable();
                    }
                } catch (e) { console.error(e); }
            }
        });
    } else if (serverCheckType === 'CATEGORY') {
        (serverSelectedProducts || []).forEach(p => {
            selectedProductIds.add(p.id);
        });
        updateProductCount();
    } else if (serverCheckType === 'AD_HOC') {
        (serverSelectedSkus || []).forEach(s => {
            selectedSkuIds.add(s.id);
            // Dựng lại Object SKU từ name
            let parts = s.name.split(' - ');
            let prodName = parts[0] || '';
            let variantParts = parts[1] ? parts[1].split(' / ') : [];
            let color = variantParts[0] || '';
            let size = variantParts[1] || '';

            selectedSkusMap.set(s.id, {
                id: s.id,
                code: s.code,
                productName: prodName,
                colorName: color,
                sizeName: size,
                zoneName: s.locationPath,
                stockQuantity: s.stockQuantity
            });
        });
        updateSkuCount();
        renderSelectedSkusTable();
    }

    // 4. Gắn sự kiện Xóa phiếu kiểm kê
    btnDeleteCheck?.addEventListener('click', () => {
        if (confirm('Bạn có chắc chắn muốn XÓA HOÀN TOÀN phiếu kiểm kê này khỏi hệ thống? Thao tác này không thể hoàn tác.')) {
            document.getElementById('deleteForm')?.submit();
        }
    });
});

function showPanel(type) {
    document.getElementById('panelPeriodic').classList.add('d-none');
    document.getElementById('panelCategory').classList.add('d-none');
    document.getElementById('panelAdhoc').classList.add('d-none');

    if (type === 'PERIODIC') {
        document.getElementById('panelPeriodic').classList.remove('d-none');
        initZonePanel();
    } else if (type === 'CATEGORY') {
        document.getElementById('panelCategory').classList.remove('d-none');
        initProductGrid('category');
    } else if (type === 'AD_HOC') {
        document.getElementById('panelAdhoc').classList.remove('d-none');
        initProductGrid('adhoc');
    }
}

// ─────────────────────────────────────────────
// 2. PERIODIC — Phễu lọc
// ─────────────────────────────────────────────
const LEVEL_LABELS = ['Khu vực', 'Dãy', 'Kệ', 'Tầng'];
const MAX_FUNNEL_LEVEL = 3;
let funnelState = [];
let currentScopeSummary = null;

function initZonePanel() {
    funnelState = [];
    updateFunnelBreadcrumb();

    // Reset all selects
    for (let i = 0; i <= MAX_FUNNEL_LEVEL; i++) {
        const sel = document.getElementById(`funnelSelect${i}`);
        const step = document.getElementById(`funnelStep${i}`);
        const arrow = document.getElementById(`funnelArrow${i}`);
        if (sel) { sel.innerHTML = `<option value="">Chọn ${LEVEL_LABELS[i]}</option>`; sel.disabled = false; }
        if (step && i > 0) step.classList.add('d-none');
        if (arrow && i >= 1) arrow.classList.add('d-none');
    }

    if (!funnelListenerAttached) {
        const funnelRow = document.getElementById('panelPeriodic');
        funnelRow?.addEventListener('change', (e) => {
            if (e.target.classList.contains('funnel-select')) {
                onFunnelChange(e);
            }
        });
        funnelListenerAttached = true;
    }

    const btnAdd = document.getElementById('btnAddPeriodicScope');
    if (btnAdd && !btnAdd.dataset.listenerAttached) {
        btnAdd.addEventListener('click', onAddPeriodicScope);
        btnAdd.dataset.listenerAttached = '1';
    }

    const btnClear = document.getElementById('btnClearAllScopes');
    if (btnClear && !btnClear.dataset.listenerAttached) {
        btnClear.addEventListener('click', () => {
            periodicScopes = [];
            renderPeriodicScopeTable();
            updateFunnelBreadcrumb();
        });
        btnClear.dataset.listenerAttached = '1';
    }

    loadFunnelLevel(0, null);
    fetchScopeSummary(null);
}

async function fetchScopeSummary(locationId) {
    const badgeEl = document.getElementById('summaryScopeBadge');
    const titleEl = document.getElementById('summaryScopeTitle');
    const aisleEl = document.getElementById('summaryAisleCount');
    const shelfEl = document.getElementById('summaryShelfCount');
    const levelEl = document.getElementById('summaryLevelCount');
    const binEl = document.getElementById('summaryBinCount');
    const skuEl = document.getElementById('summarySkuCount');
    const stockEl = document.getElementById('summaryStockQty');

    if (aisleEl) aisleEl.innerHTML = `<div class="spinner-border spinner-border-sm text-primary"></div>`;
    if (shelfEl) shelfEl.innerHTML = `<div class="spinner-border spinner-border-sm text-primary"></div>`;
    if (levelEl) levelEl.innerHTML = `<div class="spinner-border spinner-border-sm text-primary"></div>`;
    if (binEl) binEl.innerHTML = `<div class="spinner-border spinner-border-sm text-primary"></div>`;
    if (skuEl) skuEl.innerHTML = `<div class="spinner-border spinner-border-sm text-primary"></div>`;

    try {
        const url = locationId
            ? `/manager/inventorycheck/api/locations/scope-summary?locationId=${locationId}`
            : '/manager/inventorycheck/api/locations/scope-summary';
        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const data = await res.json();
        currentScopeSummary = data;

        if (badgeEl) badgeEl.textContent = data.levelLabel || 'Toàn bộ kho';
        if (titleEl) titleEl.textContent = data.locationName || 'Tổng quan kho hàng';
        if (aisleEl) aisleEl.textContent = `${data.aislesCount || 0} Dãy`;
        if (shelfEl) shelfEl.textContent = `${data.shelvesCount || 0} Kệ`;
        if (levelEl) levelEl.textContent = `${data.levelsCount || 0} Tầng`;
        if (binEl) binEl.textContent = `${data.binsCount || 0} Ngăn`;
        if (skuEl) skuEl.textContent = `${(data.skuCount || 0).toLocaleString('vi-VN')} SKU`;
        if (stockEl) stockEl.textContent = `Tổng tồn kho: ${(data.totalStock || 0).toLocaleString('vi-VN')} SP`;

        updateScopeCardStyles(data);

        return data;
    } catch (e) {
        console.error('Failed to fetch scope summary:', e);
        if (badgeEl) badgeEl.textContent = 'Lỗi';
        if (titleEl) titleEl.textContent = 'Không tải được dữ liệu';
        if (aisleEl) aisleEl.textContent = '--';
        if (shelfEl) shelfEl.textContent = '--';
        if (levelEl) levelEl.textContent = '--';
        if (binEl) binEl.textContent = '--';
        if (skuEl) skuEl.textContent = '--';
        if (stockEl) stockEl.textContent = '--';
        return null;
    }
}

function updateScopeCardStyles(data) {
    const selectedLevel = data.selectedLevel || 'WAREHOUSE';

    const wrapAisle = document.getElementById('summaryWrapAisle');
    const wrapShelf = document.getElementById('summaryWrapShelf');
    const wrapLevel = document.getElementById('summaryWrapLevel');
    const wrapBin   = document.getElementById('summaryWrapBin');

    const aisleEl = document.getElementById('summaryAisleCount');
    const shelfEl = document.getElementById('summaryShelfCount');
    const levelEl = document.getElementById('summaryLevelCount');
    const binEl   = document.getElementById('summaryBinCount');

    // Mặc định hiển thị tất cả các thẻ
    if (wrapAisle) wrapAisle.classList.remove('d-none');
    if (wrapShelf) wrapShelf.classList.remove('d-none');
    if (wrapLevel) wrapLevel.classList.remove('d-none');
    if (wrapBin)   wrapBin.classList.remove('d-none');

    if (selectedLevel === 'WAREHOUSE') {
        if (wrapLevel) wrapLevel.classList.add('d-none');
        if (aisleEl) aisleEl.textContent = `${data.aislesCount || 0} Dãy`;
        if (shelfEl) shelfEl.textContent = `${data.shelvesCount || 0} Kệ`;
        if (binEl)   binEl.textContent   = `${data.binsCount || 0} Ngăn`;
    } else if (selectedLevel === 'ZONE') {
        if (wrapLevel) wrapLevel.classList.add('d-none');
        if (aisleEl) aisleEl.textContent = `${data.aislesCount || 0} Dãy`;
        if (shelfEl) shelfEl.textContent = `${data.shelvesCount || 0} Kệ`;
        if (binEl)   binEl.textContent   = `${data.binsCount || 0} Ngăn`;
    } else if (selectedLevel === 'AISLE') {
        if (wrapAisle) wrapAisle.classList.add('d-none');
        if (wrapLevel) wrapLevel.classList.add('d-none');
        if (shelfEl) shelfEl.textContent = `${data.shelvesCount || 0} Kệ`;
        if (binEl)   binEl.textContent   = `${data.binsCount || 0} Ngăn`;
    } else if (selectedLevel === 'SHELF') {
        if (wrapAisle) wrapAisle.classList.add('d-none');
        if (wrapShelf) wrapShelf.classList.add('d-none');
        if (levelEl) levelEl.textContent = `${data.levelsCount || 0} Tầng`;
        if (binEl)   binEl.textContent   = `${data.binsCount || 0} Ngăn`;
    } else if (selectedLevel === 'LEVEL') {
        if (wrapAisle) wrapAisle.classList.add('d-none');
        if (wrapShelf) wrapShelf.classList.add('d-none');
        if (wrapLevel) wrapLevel.classList.add('d-none');
        if (binEl)   binEl.textContent   = `${data.binsCount || 0} Ngăn`;
    } else if (selectedLevel === 'BIN') {
        if (wrapAisle) wrapAisle.classList.add('d-none');
        if (wrapShelf) wrapShelf.classList.add('d-none');
        if (wrapLevel) wrapLevel.classList.add('d-none');
        if (wrapBin)   wrapBin.classList.add('d-none');
    }
}

async function loadFunnelLevel(level, parentId) {
    const sel = document.getElementById(`funnelSelect${level}`);
    if (!sel) return;
    sel.innerHTML = `<option value="">Đang tải...</option>`;
    sel.disabled = true;

    try {
        let url = level === 0 
            ? '/manager/inventorycheck/api/locations/roots'
            : `/manager/inventorycheck/api/locations/children?parentId=${parentId}`;
        const res = await fetch(url);
        const list = await res.json();

        sel.innerHTML = `<option value="">Chọn ${LEVEL_LABELS[level]}</option>`;
        list.forEach(loc => {
            const opt = document.createElement('option');
            opt.value = loc.id;
            opt.textContent = loc.name;
            opt.dataset.hasChildren = loc.hasChildren ? 'true' : 'false';
            sel.appendChild(opt);
        });
        sel.disabled = false;
    } catch (e) {
        console.error(e);
        sel.innerHTML = `<option value="">Lỗi tải dữ liệu</option>`;
    }
}

function onFunnelChange(e) {
    const select = e.target;
    const currentLevel = parseInt(select.dataset.level);
    const selectedId = select.value;
    const selectedOpt = select.options[select.selectedIndex];

    // Reset các cấp sâu hơn
    for (let i = currentLevel + 1; i <= MAX_FUNNEL_LEVEL; i++) {
        const sel = document.getElementById(`funnelSelect${i}`);
        const step = document.getElementById(`funnelStep${i}`);
        const arrow = document.getElementById(`funnelArrow${i}`);
        if (sel) sel.innerHTML = `<option value="">Chọn ${LEVEL_LABELS[i]}</option>`;
        if (step) step.classList.add('d-none');
        if (arrow) arrow.classList.add('d-none');
    }

    // Cập nhật trạng thái
    funnelState = funnelState.slice(0, currentLevel);
    if (selectedId) {
        funnelState.push({
            id: parseInt(selectedId),
            name: selectedOpt.textContent,
            levelLabel: LEVEL_LABELS[currentLevel]
        });

        // Load cấp tiếp theo nếu có
        const hasChildren = selectedOpt.dataset.hasChildren === 'true';
        const nextLevel = currentLevel + 1;
        if (hasChildren && nextLevel <= MAX_FUNNEL_LEVEL) {
            const nextStep = document.getElementById(`funnelStep${nextLevel}`);
            const nextArrow = document.getElementById(`funnelArrow${nextLevel}`);
            if (nextStep) nextStep.classList.remove('d-none');
            if (nextArrow) nextArrow.classList.remove('d-none');
            loadFunnelLevel(nextLevel, selectedId);
        }
    }

    updateFunnelBreadcrumb();

    const deepestId = funnelState.length > 0 ? funnelState[funnelState.length - 1].id : null;
    fetchScopeSummary(deepestId);
}

function updateFunnelBreadcrumb() {
    const textSpan = document.getElementById('periodicScopeText');
    const btnAdd = document.getElementById('btnAddPeriodicScope');

    if (funnelState.length === 0) {
        if (textSpan) textSpan.innerHTML = '<span class="text-muted">Chưa chọn phạm vi nào</span>';
        if (btnAdd) btnAdd.disabled = true;
        return;
    }

    const pathStr = funnelState.map(lv => lv.name).join(' &gt; ');
    const deepest = funnelState[funnelState.length - 1];
    if (textSpan) {
        textSpan.innerHTML = `Đang chọn: <strong>${pathStr}</strong> <span class="badge bg-secondary ms-1">${deepest.levelLabel}</span>`;
    }
    if (btnAdd) btnAdd.disabled = false;
}

function onAddPeriodicScope() {
    if (funnelState.length === 0) return;

    const deepest = funnelState[funnelState.length - 1];
    const pathStr = funnelState.map(lv => lv.name).join(' &gt; ');

    // Tránh trùng lặp
    const exists = periodicScopes.some(s => s.id === deepest.id);
    if (exists) {
        showToast('Khu vực này đã có trong danh sách!', 'warning');
        return;
    }

    periodicScopes.push({
        id: deepest.id,
        name: deepest.name,
        levelLabel: deepest.levelLabel,
        path: pathStr,
        skuCount: currentScopeSummary ? (currentScopeSummary.skuCount || 0) : 0,
        totalStock: currentScopeSummary ? (currentScopeSummary.totalStock || 0) : 0
    });

    renderPeriodicScopeTable();
    initZonePanel(); // reset phễu
}

function renderPeriodicScopeTable() {
    const tbody = document.getElementById('periodicScopeTableBody');
    const countEl = document.getElementById('periodicScopeCount');
    const textCountEl = document.getElementById('zoneSelectionCount');

    if (countEl) countEl.textContent = periodicScopes.length;

    if (periodicScopes.length === 0) {
        tbody.innerHTML = `
            <tr id="periodicEmptyRow">
                <td colspan="5" class="text-center py-4 text-muted">
                    <i class="bi bi-info-circle me-1"></i>Chưa có phạm vi nào được thêm vào.
                </td>
            </tr>`;
        if (textCountEl) textCountEl.textContent = 'Chưa chọn phạm vi nào';
        return;
    }

    let html = '';
    periodicScopes.forEach((s, idx) => {
        const skuBadge = s.skuCount !== undefined
            ? `<span class="badge bg-info-subtle text-info border border-info-subtle">~${s.skuCount.toLocaleString('vi-VN')} SKU</span>`
            : `<span class="badge bg-light text-muted border">-- SKU</span>`;
        html += `
            <tr data-id="${s.id}">
                <td class="fw-semibold text-dark">${escHtml(s.name)}</td>
                <td><span class="badge bg-light text-dark border">${escHtml(s.levelLabel)}</span></td>
                <td class="text-secondary small">${escHtml(s.path)}</td>
                <td class="text-end">${skuBadge}</td>
                <td class="text-center">
                    <button type="button" class="btn btn-sm btn-outline-danger btn-remove-scope" data-idx="${idx}">
                        <i class="bi bi-trash"></i>
                    </button>
                </td>
            </tr>`;
    });

    tbody.innerHTML = html;
    if (textCountEl) textCountEl.textContent = `Đã thêm ${periodicScopes.length} phạm vi kiểm kê`;

    tbody.querySelectorAll('.btn-remove-scope').forEach(btn => {
        btn.addEventListener('click', () => {
            const idx = parseInt(btn.dataset.idx);
            periodicScopes.splice(idx, 1);
            renderPeriodicScopeTable();
        });
    });
}

// ─────────────────────────────────────────────
// 3. CATEGORY / AD_HOC — Load sản phẩm & biến thể
// ─────────────────────────────────────────────
async function initProductGrid(mode) {
    try {
        const res = await fetch('/manager/inventorycheck/api/products');
        if (!res.ok) throw new Error('Network error');
        allProducts = await res.json();
        
        if (mode === 'category') {
            renderProductGrid();
        } else {
            renderAdhocProductList();
        }
    } catch (e) {
        console.error(e);
        const el = mode === 'category'
            ? document.getElementById('productGrid')
            : document.getElementById('adhocProductList');
        el.innerHTML = '<div class="text-danger text-center py-3">Không thể tải danh sách sản phẩm.</div>';
    }
}

// ─── CATEGORY: Product Grid ─────────────────
function renderProductGrid() {
    const grid = document.getElementById('productGrid');
    const catFilter = document.getElementById('filterCategory')?.value || '';
    const seaFilter = document.getElementById('filterSeason')?.value || '';
    const txtFilter = document.getElementById('filterProductSearch')?.value?.toLowerCase() || '';

    const filtered = allProducts.filter(p => {
        const matchCat = !catFilter || String(p.categoryId) === catFilter;
        const matchSea = !seaFilter || String(p.seasonId) === seaFilter;
        const matchTxt = !txtFilter || p.name.toLowerCase().includes(txtFilter);
        return matchCat && matchSea && matchTxt;
    });

    if (filtered.length === 0) {
        grid.innerHTML = '<div class="text-muted text-center py-3 col-span-full">Không có sản phẩm nào phù hợp.</div>';
        return;
    }

    grid.innerHTML = filtered.map(p => {
        const isSelected = selectedProductIds.has(p.id);
        return `
        <div class="product-checkbox-card ${isSelected ? 'is-selected' : ''}" data-product-id="${p.id}">
            <input type="checkbox" class="product-checkbox d-none" name="productIds" value="${p.id}" ${isSelected ? 'checked' : ''}>
            <div class="flex-column w-100">
                <div class="product-cb-name">${escHtml(p.name)}</div>
                <div class="product-cb-meta">${escHtml(p.categoryName || '')}${p.seasonName ? ' • ' + escHtml(p.seasonName) : ''}</div>
            </div>
            <i class="bi bi-check-circle-fill product-cb-check"></i>
        </div>`;
    }).join('');

    grid.querySelectorAll('.product-checkbox-card').forEach(card => {
        card.addEventListener('click', () => {
            const cb = card.querySelector('input[type="checkbox"]');
            cb.checked = !cb.checked;
            const pid = parseInt(card.dataset.productId);
            if (cb.checked) {
                selectedProductIds.add(pid);
                card.classList.add('is-selected');
            } else {
                selectedProductIds.delete(pid);
                card.classList.remove('is-selected');
            }
            updateProductCount();
        });
    });

    updateProductCount();
}

function updateProductCount() {
    const el = document.getElementById('productSelectionCount');
    if (el) el.textContent = selectedProductIds.size > 0
        ? `Đã chọn ${selectedProductIds.size} sản phẩm`
        : 'Chưa chọn sản phẩm nào';
}

['filterCategory', 'filterSeason'].forEach(id => {
    document.getElementById(id)?.addEventListener('change', renderProductGrid);
});
document.getElementById('filterProductSearch')?.addEventListener('input', renderProductGrid);

document.getElementById('btnSelectAllProducts')?.addEventListener('click', () => {
    allProducts.forEach(p => selectedProductIds.add(p.id));
    renderProductGrid();
});
document.getElementById('btnClearAllProducts')?.addEventListener('click', () => {
    selectedProductIds.clear();
    renderProductGrid();
});

// ─── AD_HOC: SKU Selection ──────────────────
function renderAdhocProductList() {
    const list = document.getElementById('adhocProductList');
    const catFilter = document.getElementById('adhocFilterCategory')?.value || '';
    const seaFilter = document.getElementById('adhocFilterSeason')?.value || '';
    const txtFilter = document.getElementById('adhocProductSearch')?.value?.toLowerCase() || '';

    const filtered = allProducts.filter(p => {
        const matchCat = !catFilter || String(p.categoryId) === catFilter;
        const matchSea = !seaFilter || String(p.seasonId) === seaFilter;
        const matchTxt = !txtFilter || p.name.toLowerCase().includes(txtFilter);
        return matchCat && matchSea && matchTxt;
    });

    if (filtered.length === 0) {
        list.innerHTML = '<div class="text-muted text-center py-3">Không có sản phẩm nào.</div>';
        return;
    }

    list.innerHTML = filtered.map(p => `
        <div class="adhoc-product-item ${activeProductId === p.id ? 'active' : ''}" data-product-id="${p.id}">
            <i class="bi bi-box-seam text-muted"></i>
            <span>${escHtml(p.name)}</span>
        </div>
    `).join('');

    list.querySelectorAll('.adhoc-product-item').forEach(item => {
        item.addEventListener('click', async () => {
            const pid = parseInt(item.dataset.productId);
            activeProductId = pid;
            list.querySelectorAll('.adhoc-product-item').forEach(i => i.classList.remove('active'));
            item.classList.add('active');
            await loadSkusForProduct(pid);
        });
    });
}

async function loadSkusForProduct(productId) {
    const panel = document.getElementById('adhocSkuPanel');
    panel.innerHTML = '<div class="text-center py-3"><div class="spinner-border spinner-border-sm"></div></div>';
    try {
        const res = await fetch(`/manager/inventorycheck/api/skus-by-product?productId=${productId}`);
        const skus = await res.json();
        activeProductSkus = skus;

        if (skus.length === 0) {
            panel.innerHTML = '<div class="text-muted text-center py-3">Sản phẩm này không có SKU nào.</div>';
            return;
        }

        panel.innerHTML = skus.map(s => {
            const isChecked = selectedSkuIds.has(s.id);
            return `
            <div class="sku-checkbox-card ${isChecked ? 'is-selected' : ''}" data-sku-id="${s.id}">
                <input type="checkbox" class="sku-checkbox d-none" name="skuIds" value="${s.id}" ${isChecked ? 'checked' : ''}>
                <span class="sku-cb-code">${escHtml(s.code)}</span>
                <span class="sku-cb-variant">${escHtml(s.colorName)} / ${escHtml(s.sizeName)}</span>
                <span class="sku-cb-stock">Tồn: ${s.stockQuantity}</span>
            </div>`;
        }).join('');

        panel.querySelectorAll('.sku-checkbox-card').forEach(card => {
            card.addEventListener('click', () => {
                const cb = card.querySelector('input');
                cb.checked = !cb.checked;
                const sid = parseInt(card.dataset.skuId);
                const skuObj = activeProductSkus.find(s => s.id === sid);

                if (cb.checked) {
                    selectedSkuIds.add(sid);
                    card.classList.add('is-selected');
                    if (skuObj) selectedSkusMap.set(sid, skuObj);
                } else {
                    selectedSkuIds.delete(sid);
                    card.classList.remove('is-selected');
                    selectedSkusMap.delete(sid);
                }
                updateSkuCount();
                renderSelectedSkusTable();
            });
        });

        updateSkuCount();
    } catch (e) {
        panel.innerHTML = '<div class="text-danger text-center py-3">Lỗi tải SKU.</div>';
    }
}

function updateSkuCount() {
    const el = document.getElementById('skuSelectionCount');
    if (el) el.textContent = selectedSkuIds.size > 0
        ? `Đã chọn ${selectedSkuIds.size} SKU`
        : 'Chưa chọn SKU nào';
}

function renderSelectedSkusTable() {
    const tbody = document.getElementById('adhocSelectedSkusTableBody');
    if (!tbody) return;

    if (selectedSkusMap.size === 0) {
        tbody.innerHTML = `
            <tr>
                <td colspan="5" class="text-center py-4 text-muted">
                    <i class="bi bi-info-circle me-1"></i>Chưa có SKU nào được thêm vào danh sách kiểm kê.
                </td>
            </tr>`;
        return;
    }

    let html = '';
    selectedSkusMap.forEach(s => {
        html += `
            <tr data-sku-id="${s.id}">
                <td class="font-monospace fw-semibold">${escHtml(s.code)}</td>
                <td>
                    <div class="fw-semibold text-dark">${escHtml(s.productName)}</div>
                    <small class="text-muted">${escHtml(s.colorName)} / ${escHtml(s.sizeName)}</small>
                </td>
                <td><span class="badge bg-light text-dark border">${escHtml(s.zoneName)}</span></td>
                <td class="text-end font-monospace fw-bold">${s.stockQuantity}</td>
                <td class="text-center">
                    <button type="button" class="btn btn-sm btn-outline-danger btn-remove-selected-sku" data-sku-id="${s.id}">
                        <i class="bi-trash-fill"></i>
                    </button>
                </td>
            </tr>`;
    });

    tbody.innerHTML = html;

    // Gắn sự kiện xóa
    tbody.querySelectorAll('.btn-remove-selected-sku').forEach(btn => {
        btn.addEventListener('click', () => {
            const sid = parseInt(btn.dataset.skuId);
            selectedSkuIds.delete(sid);
            selectedSkusMap.delete(sid);

            updateSkuCount();
            renderSelectedSkusTable();

            // Deselect card nếu đang hiển thị
            const card = document.querySelector(`#adhocSkuPanel .sku-checkbox-card[data-sku-id="${sid}"]`);
            if (card) {
                card.classList.remove('is-selected');
                const cb = card.querySelector('input');
                if (cb) cb.checked = false;
            }
        });
    });
}

['adhocFilterCategory', 'adhocFilterSeason'].forEach(id => {
    document.getElementById(id)?.addEventListener('change', renderAdhocProductList);
});
document.getElementById('adhocProductSearch')?.addEventListener('input', renderAdhocProductList);

document.getElementById('btnSelectAllSkus')?.addEventListener('click', () => {
    document.querySelectorAll('#adhocSkuPanel .sku-checkbox').forEach(cb => {
        cb.checked = true;
        const sid = parseInt(cb.value);
        selectedSkuIds.add(sid);
        const skuObj = activeProductSkus.find(s => s.id === sid);
        if (skuObj) selectedSkusMap.set(sid, skuObj);
    });
    document.querySelectorAll('#adhocSkuPanel .sku-checkbox-card').forEach(c => c.classList.add('is-selected'));
    updateSkuCount();
    renderSelectedSkusTable();
});
document.getElementById('btnClearAllSkus')?.addEventListener('click', () => {
    document.querySelectorAll('#adhocSkuPanel .sku-checkbox').forEach(cb => {
        cb.checked = false;
        const sid = parseInt(cb.value);
        selectedSkuIds.delete(sid);
        selectedSkusMap.delete(sid);
    });
    document.querySelectorAll('#adhocSkuPanel .sku-checkbox-card').forEach(c => c.classList.remove('is-selected'));
    updateSkuCount();
    renderSelectedSkusTable();
});

// ─────────────────────────────────────────────
// 4. LƯU THAY ĐỔI
// ─────────────────────────────────────────────
let isSavingInventoryCheck = false;

btnSaveCheck?.addEventListener('click', () => {
    if (isSavingInventoryCheck) return;

    const notes = document.getElementById('notesInput')?.value || '';

    // Validate
    if (serverCheckType === 'PERIODIC') {
        if (periodicScopes.length === 0) {
            showToast('Vui lòng thêm ít nhất 1 phạm vi kiểm kê!', 'warning');
            return;
        }
    } else if (serverCheckType === 'CATEGORY') {
        if (selectedProductIds.size === 0) {
            showToast('Vui lòng chọn ít nhất 1 sản phẩm!', 'warning');
            return;
        }
    } else if (serverCheckType === 'AD_HOC') {
        if (selectedSkuIds.size === 0) {
            showToast('Vui lòng chọn ít nhất 1 SKU!', 'warning');
            return;
        }
    }

    const form = document.getElementById('submissionForm');
    if (!form) return;

    isSavingInventoryCheck = true;
    btnSaveCheck.disabled = true;
    btnSaveCheck.innerHTML = '<i class="fa-solid fa-spinner fa-spin me-1"></i> Đang lưu...';

    // Xóa các input cũ (ngoại trừ token CSRF tự sinh của Spring và trường code có sẵn)
    const oldInputs = form.querySelectorAll('input:not([name="_csrf"]):not([name="code"])');
    oldInputs.forEach(input => input.remove());

    const appendHidden = (name, value) => {
        const input = document.createElement('input');
        input.type = 'hidden';
        input.name = name;
        input.value = value;
        form.appendChild(input);
    };

    appendHidden('notes', notes);

    if (serverCheckType === 'PERIODIC') {
        periodicScopes.forEach(s => appendHidden('zoneIds', s.id));
    } else if (serverCheckType === 'CATEGORY') {
        selectedProductIds.forEach(id => appendHidden('productIds', id));
    } else if (serverCheckType === 'AD_HOC') {
        selectedSkuIds.forEach(id => appendHidden('skuIds', id));
    }

    form.submit();
});

// ─────────────────────────────────────────────
// UTILS
// ─────────────────────────────────────────────
function escHtml(str) {
    return String(str || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

function closeToast(toastId) {
    const toast = document.getElementById(toastId);
    if (toast) {
        toast.style.transition = "opacity 0.3s ease, transform 0.3s ease";
        toast.style.opacity = "0";
        toast.style.transform = "translateY(-20px)";
        setTimeout(() => {
            if (toast.parentNode) toast.remove();
        }, 300);
    }
}

function showToast(message, type = 'success') {
    const toastId = "toast-" + Date.now();
    let iconClass = "fa-solid fa-circle-check";
    let title = "Thành công";
    let toastClass = "toast-success";

    if (type === "danger" || type === "error") {
        iconClass = "fa-solid fa-circle-exclamation";
        title = "Thất bại";
        toastClass = "toast-error";
    } else if (type === "warning") {
        iconClass = "fa-solid fa-triangle-exclamation";
        title = "Cảnh báo";
        toastClass = "toast-error";
    }

    const toast = document.createElement("div");
    toast.id = toastId;
    toast.className = `toast-custom ${toastClass}`;
    toast.innerHTML = `
        <div class="toast-body">
            <div class="toast-content-wrapper">
                <i class="${iconClass} toast-icon"></i>
                <div class="toast-text">
                    <h6 class="toast-title">${title}</h6>
                    <p class="toast-message">${message}</p>
                </div>
            </div>
            <div class="toast-action-bar">
                <button type="button" class="btn-success-toast-close" onclick="closeToast('${toastId}')">Đóng</button>
            </div>
        </div>
    `;

    document.body.appendChild(toast);
    setTimeout(() => closeToast(toastId), 4000);
}
