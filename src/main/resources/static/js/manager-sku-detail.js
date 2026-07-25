/**
 * manager-sku-detail.js
 * Quản lý Phễu Vị Trí Lưu Kho 5 Cấp Động cho trang Chi Tiết SKU (/manager/skus/{id})
 * Bao gồm:
 *   - Auto-query & hiển thị phân tầng 5 cấp vị trí theo locationPathIds đã gán
 *   - AJAX load động vị trí con khi thay đổi cấp trên
 *   - Cập nhật ID vị trí mới vào input hidden locationId để submit về Controller
 */

document.addEventListener("DOMContentLoaded", function () {
    const SKU_FUNNEL_LABELS = ['Khu vực', 'Dãy', 'Kệ', 'Tầng', 'Ngăn'];
    const MAX_DEFAULT_FUNNEL = 4; // 5 cấp: 0 -> 4
    const locationDataCache = {};

    function escStr(str) {
        return String(str || '').replace(/"/g, '&quot;').replace(/'/g, '&#39;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    }

    async function fetchLocationDataCached(level, parentId) {
        const key = level === 0 ? 'zones' : `children_${parentId}`;
        if (locationDataCache[key]) {
            return locationDataCache[key];
        }
        const url = level === 0
            ? '/manager/skus/api/locations/zones'
            : `/manager/skus/api/locations/children?parentId=${parentId}`;
        const res = await fetch(url);
        if (!res.ok) throw new Error(`HTTP ${res.status}`);
        const data = await res.json();
        locationDataCache[key] = data;
        return data;
    }

    async function initSkuDetailLocationFunnel() {
        const funnelWrapper = document.querySelector('.sku-location-funnel-wrapper');
        if (!funnelWrapper) return;

        const pathAttr = funnelWrapper.getAttribute('data-path');
        let pathIds = [];
        try {
            pathIds = JSON.parse(pathAttr || '[]');
        } catch (e) {
            console.error('Error parsing location pathIds:', pathAttr, e);
        }

        let rowFunnelState = [];

        // Gắn sự kiện change cho các select vị trí
        funnelWrapper.addEventListener('change', function (e) {
            if (e.target.classList.contains('sku-row-funnel-select')) {
                onFunnelChange(funnelWrapper, e.target, rowFunnelState);
            }
        });

        // Tự động nạp dữ liệu và chọn sẵn đúng phân tầng theo pathIds ban đầu
        let currentParentId = null;
        const selects = funnelWrapper.querySelectorAll('.sku-row-funnel-select');
        const allSteps = funnelWrapper.querySelectorAll('.sku-funnel-step');

        for (let lvl = 0; lvl <= MAX_DEFAULT_FUNNEL; lvl++) {
            const sel = Array.from(selects).find(s => parseInt(s.dataset.level) === lvl);
            const step = Array.from(allSteps).find(s => parseInt(s.dataset.funnelLevel) === lvl);
            if (!sel || !step) break;

            try {
                const data = await fetchLocationDataCached(lvl, currentParentId);
                const ph = `Chọn ${SKU_FUNNEL_LABELS[lvl]}`;
                sel.innerHTML = data.length === 0
                    ? `<option value="">(Không có dữ liệu)</option>`
                    : `<option value="">${ph}</option>` +
                      data.map(loc => `<option value="${loc.id}" data-name="${escStr(loc.name)}" data-has-children="${loc.hasChildren}">${escStr(loc.name)}</option>`).join('');

                step.classList.remove('d-none');

                if (lvl < pathIds.length) {
                    const pathId = pathIds[lvl];
                    sel.value = pathId;
                    currentParentId = pathId;

                    const selectedOpt = sel.options[sel.selectedIndex];
                    const selectedName = selectedOpt ? selectedOpt.getAttribute('data-name') : '';
                    rowFunnelState[lvl] = { id: pathId, name: selectedName };

                    const hasChildren = selectedOpt ? selectedOpt.getAttribute('data-has-children') === 'true' : false;
                    if (!hasChildren || lvl === MAX_DEFAULT_FUNNEL) {
                        break;
                    }
                } else {
                    break;
                }
            } catch (err) {
                console.error('[SKU-DETAIL-FUNNEL] Error loading level', lvl, err);
                break;
            }
        }
        updateLocationDisplay(funnelWrapper, rowFunnelState);
    }

    async function onFunnelChange(wrapper, sel, rowFunnelState) {
        const level = parseInt(sel.dataset.level);
        const selectedId = sel.value;
        const selectedOpt = sel.options[sel.selectedIndex];
        const selectedName = selectedId ? selectedOpt.getAttribute('data-name') : '';
        const hasChildren = selectedId ? selectedOpt.getAttribute('data-has-children') === 'true' : false;

        // Truncate state từ cấp này trở đi
        rowFunnelState.length = level;

        // Ẩn tất cả các cấp phía sau
        const selects = wrapper.querySelectorAll('.sku-row-funnel-select');
        const allSteps = wrapper.querySelectorAll('.sku-funnel-step');
        for (let l = level + 1; l <= MAX_DEFAULT_FUNNEL; l++) {
            const nextStep = Array.from(allSteps).find(s => parseInt(s.dataset.funnelLevel) === l);
            const nextSel = Array.from(selects).find(s => parseInt(s.dataset.level) === l);
            if (nextStep) nextStep.classList.add('d-none');
            if (nextSel) { nextSel.innerHTML = ''; nextSel.value = ''; }
        }

        if (!selectedId) {
            updateLocationDisplay(wrapper, rowFunnelState);
            return;
        }

        rowFunnelState[level] = { id: selectedId, name: selectedName };

        if (hasChildren && level < MAX_DEFAULT_FUNNEL) {
            const nextLevel = level + 1;
            const nextStep = Array.from(allSteps).find(s => parseInt(s.dataset.funnelLevel) === nextLevel);
            const nextSel = Array.from(selects).find(s => parseInt(s.dataset.level) === nextLevel);

            if (nextStep && nextSel) {
                nextSel.innerHTML = `<option value=""> Đang tải... </option>`;
                nextSel.disabled = true;
                nextStep.classList.remove('d-none');

                try {
                    const data = await fetchLocationDataCached(nextLevel, selectedId);
                    nextSel.disabled = false;
                    const ph = `Chọn ${SKU_FUNNEL_LABELS[nextLevel]}`;
                    nextSel.innerHTML = data.length === 0
                        ? `<option value="">(Không có dữ liệu)</option>`
                        : `<option value="">${ph}</option>` +
                          data.map(loc => `<option value="${loc.id}" data-name="${escStr(loc.name)}" data-has-children="${loc.hasChildren}">${escStr(loc.name)}</option>`).join('');
                } catch (err) {
                    if (nextSel) { nextSel.innerHTML = `<option value=""> Lỗi tải </option>`; nextSel.disabled = false; }
                    console.error('[SKU-DETAIL-FUNNEL] Error fetching next level', nextLevel, err);
                }
            }
        }
        updateLocationDisplay(wrapper, rowFunnelState);
    }

    function updateLocationDisplay(wrapper, rowFunnelState) {
        const locInput = wrapper.querySelector('.sku-location-id-input');
        const badgeText = wrapper.querySelector('.sku-location-badge-text');

        const validSteps = rowFunnelState.filter(st => st && st.id);
        const lastStep = validSteps[validSteps.length - 1];

        if (locInput) locInput.value = lastStep ? lastStep.id : '';
        if (badgeText) {
            badgeText.textContent = validSteps.length > 0
                ? validSteps.map(s => s.name).join(' > ')
                : 'Chưa chọn vị trí kho';
        }
    }

    // Kích hoạt phễu vị trí khi DOM sẵn sàng
    initSkuDetailLocationFunnel();
});
