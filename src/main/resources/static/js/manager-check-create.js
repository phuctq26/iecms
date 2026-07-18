/**
 * manager-check-create.js v3
 * Xử lý luồng 2 bước: Chọn hình thức → Cấu hình phiếu kiểm kê
 */

// ─────────────────────────────────────────────
// 1. BƯỚC 1 — Chọn hình thức kiểm kê
// ─────────────────────────────────────────────
const typeRadios = document.querySelectorAll('input[name="checkTypeSelect"]');
const btnConfirmType = document.getElementById('btnConfirmType');
const stepSelectType = document.getElementById('stepSelectType');
const stepConfigCheck = document.getElementById('stepConfigCheck');
const btnBackToStep1 = document.getElementById('btnBackToStep1');

let selectedCheckType = null;

typeRadios.forEach(radio => {
    radio.addEventListener('change', () => {
        selectedCheckType = radio.value;
        btnConfirmType.disabled = false;
    });
});

btnConfirmType.addEventListener('click', () => {
    if (!selectedCheckType) return;

    // Cập nhật thông tin Header read-only
    document.getElementById('infoDateCreated').textContent = formatDateTime(new Date());
    document.getElementById('infoCheckType').textContent = getTypeName(selectedCheckType);

    // Ẩn bước 1, hiện bước 2
    stepSelectType.classList.add('d-none');
    stepConfigCheck.classList.remove('d-none');

    // Hiển thị đúng panel tương ứng
    showPanel(selectedCheckType);
});

btnBackToStep1.addEventListener('click', () => {
    stepConfigCheck.classList.add('d-none');
    stepSelectType.classList.remove('d-none');
});

function getTypeName(type) {
    const map = {
        PERIODIC: 'Kiểm kê theo khu vực',
        CATEGORY: 'Kiểm kê theo nhóm sản phẩm',
        AD_HOC: 'Kiểm kê theo SKU'
    };
    return map[type] || type;
}

function formatDateTime(date) {
    return date.toLocaleString('vi-VN', {
        day: '2-digit', month: '2-digit', year: 'numeric',
        hour: '2-digit', minute: '2-digit'
    });
}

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
// 2. PERIODIC — Xử lý chọn khu vực kệ kho
// ─────────────────────────────────────────────
function initZonePanel() {
    const zoneCheckboxes = document.querySelectorAll('.zone-checkbox');

    function updateZoneCount() {
        const count = document.querySelectorAll('.zone-checkbox:checked').length;
        const countEl = document.getElementById('zoneSelectionCount');
        countEl.textContent = count > 0 ? `Đã chọn ${count} khu vực` : 'Chưa chọn khu vực nào';
    }

    zoneCheckboxes.forEach(cb => cb.addEventListener('change', updateZoneCount));
    updateZoneCount();

    document.getElementById('btnSelectAllZones').addEventListener('click', () => {
        zoneCheckboxes.forEach(cb => { cb.checked = true; });
        updateZoneCount();
    });

    document.getElementById('btnClearAllZones').addEventListener('click', () => {
        zoneCheckboxes.forEach(cb => { cb.checked = false; });
        updateZoneCount();
    });
}

// ─────────────────────────────────────────────
// 3. CATEGORY / AD_HOC — Load danh sách sản phẩm
// ─────────────────────────────────────────────
let allProducts = [];
let selectedProductIds = new Set();
let selectedSkuIds = new Set();
let selectedSkusMap = new Map(); // key: skuId, value: SKU object
let activeProductSkus = []; // list of SKUs for the currently clicked product
let activeProductId = null;

async function initProductGrid(mode) {
    try {
        const res = await fetch('/manager/inventorycheck/api/products');
        if (!res.ok) throw new Error('Network error');
        allProducts = await res.json();
        renderProductGrid(mode);
        if (mode === 'adhoc') renderAdhocProductList();
    } catch (e) {
        console.error('Failed to load products:', e);
        const el = mode === 'category'
            ? document.getElementById('productGrid')
            : document.getElementById('adhocProductList');
        el.innerHTML = '<div class="text-danger text-center py-3"><i class="bi bi-exclamation-circle me-1"></i>Không thể tải danh sách sản phẩm.</div>';
    }
}

// ─── CATEGORY: Product Grid ─────────────────
function renderProductGrid(mode) {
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

    // Gắn sự kiện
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

// Gắn bộ lọc CATEGORY
['filterCategory', 'filterSeason'].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.addEventListener('change', () => renderProductGrid('category'));
});
const searchInput = document.getElementById('filterProductSearch');
if (searchInput) {
    searchInput.addEventListener('input', () => renderProductGrid('category'));
}

// Bulk actions CATEGORY
const btnSelectAllProducts = document.getElementById('btnSelectAllProducts');
const btnClearAllProducts = document.getElementById('btnClearAllProducts');
if (btnSelectAllProducts) {
    btnSelectAllProducts.addEventListener('click', () => {
        allProducts.forEach(p => selectedProductIds.add(p.id));
        renderProductGrid('category');
    });
}
if (btnClearAllProducts) {
    btnClearAllProducts.addEventListener('click', () => {
        selectedProductIds.clear();
        renderProductGrid('category');
    });
}

// ─── AD_HOC: Danh sách sản phẩm bên trái ───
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

// Load SKUs của sản phẩm được chọn (AD_HOC)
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

// Bulk actions AD_HOC
const btnSelectAllSkus = document.getElementById('btnSelectAllSkus');
const btnClearAllSkus = document.getElementById('btnClearAllSkus');

// Lọc danh sách sản phẩm AD_HOC
['adhocFilterCategory', 'adhocFilterSeason'].forEach(id => {
    const el = document.getElementById(id);
    if (el) el.addEventListener('change', renderAdhocProductList);
});
const adhocSearchInput = document.getElementById('adhocProductSearch');
if (adhocSearchInput) {
    adhocSearchInput.addEventListener('input', renderAdhocProductList);
}

if (btnSelectAllSkus) {
    btnSelectAllSkus.addEventListener('click', () => {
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
}
if (btnClearAllSkus) {
    btnClearAllSkus.addEventListener('click', () => {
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
}

// ─────────────────────────────────────────────
// 4. NÚT LƯU — Gửi form lên Backend
// ─────────────────────────────────────────────
let isSavingInventoryCheck = false;
const btnSaveCheck = document.getElementById('btnSaveCheck');

btnSaveCheck?.addEventListener('click', () => {
    if (isSavingInventoryCheck) return;

    const notes = document.getElementById('notesInput')?.value || '';

    // Validate
    if (selectedCheckType === 'PERIODIC') {
        const checkedZones = document.querySelectorAll('.zone-checkbox:checked');
        if (checkedZones.length === 0) {
            showToast('Vui lòng chọn ít nhất 1 khu vực kệ kho!', 'warning');
            return;
        }
    } else if (selectedCheckType === 'CATEGORY') {
        if (selectedProductIds.size === 0) {
            showToast('Vui lòng chọn ít nhất 1 sản phẩm!', 'warning');
            return;
        }
    } else if (selectedCheckType === 'AD_HOC') {
        if (selectedSkuIds.size === 0) {
            showToast('Vui lòng chọn ít nhất 1 SKU!', 'warning');
            return;
        }
    }

    // Sử dụng form ẩn có sẵn trong HTML (đã được Thymeleaf tự động render kèm thẻ CSRF)
    const form = document.getElementById('submissionForm');
    if (!form) {
        showToast('Lỗi hệ thống: Không tìm thấy form gửi dữ liệu.', 'error');
        return;
    }

    // Khóa nút để tránh click nhiều lần
    isSavingInventoryCheck = true;
    btnSaveCheck.disabled = true;
    btnSaveCheck.innerHTML = '<i class="fa-solid fa-spinner fa-spin me-1"></i> Đang lưu...';

    // Xóa các input cũ (ngoại trừ token CSRF tự sinh của Spring)
    const oldInputs = form.querySelectorAll('input:not([name="_csrf"])');
    oldInputs.forEach(input => input.remove());

    const appendHidden = (name, value) => {
        const input = document.createElement('input');
        input.type = 'hidden';
        input.name = name;
        input.value = value;
        form.appendChild(input);
    };

    appendHidden('type', selectedCheckType);
    appendHidden('notes', notes);

    if (selectedCheckType === 'PERIODIC') {
        document.querySelectorAll('.zone-checkbox:checked').forEach(cb => appendHidden('zoneIds', cb.value));
    } else if (selectedCheckType === 'CATEGORY') {
        selectedProductIds.forEach(id => appendHidden('productIds', id));
    } else if (selectedCheckType === 'AD_HOC') {
        selectedSkuIds.forEach(id => appendHidden('skuIds', id));
    }

    form.submit();
});

// ─────────────────────────────────────────────
// Utils
// ─────────────────────────────────────────────
function escHtml(str) {
    return String(str || '').replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;').replace(/"/g, '&quot;');
}

// Định nghĩa closeToast ở global scope để các nút HTML onclick="closeToast(...)" gọi được
function closeToast(toastId) {
    const toast = document.getElementById(toastId);
    if (toast) {
        toast.style.transition = "opacity 0.3s ease, transform 0.3s ease";
        toast.style.opacity = "0";
        toast.style.transform = "translateY(-20px)";
        setTimeout(() => {
            if (toast.parentNode) {
                toast.remove();
            }
        }, 300);
    }
}

function showToast(message, type = 'success') {
    // Generate a unique ID for the toast
    const toastId = "toast-" + Date.now();

    // Determine icon and title based on type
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
    } else if (type === "info") {
        iconClass = "fa-solid fa-circle-info";
        title = "Thông báo";
        toastClass = "toast-success";
    }

    // Create toast container
    const toast = document.createElement("div");
    toast.id = toastId;
    toast.className = `toast-custom ${toastClass}`;

    // HTML structure exactly matching manager toasts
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

    // Append to body
    document.body.appendChild(toast);

    // Auto dismiss after 4 seconds
    setTimeout(() => {
        closeToast(toastId);
    }, 4000);
}

// Auto dismiss Thymeleaf toast messages on load
document.addEventListener("DOMContentLoaded", function () {
    const toasts = document.querySelectorAll(".toast-custom");
    toasts.forEach(function (toast) {
        setTimeout(function () {
            closeToast(toast.id);
        }, 4000);
    });
});
