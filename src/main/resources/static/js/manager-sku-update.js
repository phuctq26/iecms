document.addEventListener("DOMContentLoaded", function () {
    const SKU_FUNNEL_LABELS = ['Khu vực', 'Dãy', 'Kệ', 'Tầng', 'Ngăn'];
    const MAX_DEFAULT_FUNNEL = 4; // 5 cấp: 0→4

    let locationDataCache = {}; // Cache AJAX dữ liệu vị trí

    // Hàm fetch dữ liệu vị trí sử dụng cache
    async function fetchLocationData(level, parentId) {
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

    async function initUpdateLocationFunnel() {
        const funnelContainer = document.getElementById('skuLocationFunnel');
        if (!funnelContainer) return;

        // Gắn sự kiện change cho các select
        funnelContainer.addEventListener('change', function (e) {
            if (e.target.classList.contains('sku-update-funnel-select')) {
                onFunnelSelectChange(e.target);
            }
        });

        // Tự động load và gán giá trị theo đường đi vị trí hiện tại của SKU (locationPathIds)
        let currentParentId = null;
        let currentLocationPath = [];
        const pathAttr = funnelContainer ? funnelContainer.getAttribute('data-path') : null;
        if (pathAttr) {
            try {
                currentLocationPath = JSON.parse(pathAttr);
            } catch (err) {
                console.error("Parse data-path error:", err);
            }
        }
        const pathLen = Array.isArray(currentLocationPath) ? currentLocationPath.length : 0;

        for (let lvl = 0; lvl <= MAX_DEFAULT_FUNNEL; lvl++) {
            const step = document.getElementById(`skuFunnelStep${lvl}`);
            const sel = document.getElementById(`skuFunnelSelect${lvl}`);
            if (!sel || !step) break;

            try {
                const data = await fetchLocationData(lvl, currentParentId);
                const ph = `Chọn ${SKU_FUNNEL_LABELS[lvl]}`;
                sel.innerHTML = data.length === 0
                    ? `<option value="">(Không có dữ liệu)</option>`
                    : `<option value="">${ph}</option>` +
                      data.map(loc => `<option value="${loc.id}" data-name="${escStr(loc.name)}" data-has-children="${loc.hasChildren}">${escStr(loc.name)}</option>`).join('');

                step.classList.remove('d-none');

                // Nếu cấp này nằm trong đường đi hiện tại của SKU
                if (lvl < pathLen) {
                    const currentPathNode = currentLocationPath[lvl];
                    const targetId = (typeof currentPathNode === 'object' && currentPathNode !== null) ? currentPathNode.id : currentPathNode;
                    sel.value = targetId;
                    currentParentId = targetId;

                    const selectedOpt = sel.options[sel.selectedIndex];
                    const hasChildren = selectedOpt ? selectedOpt.getAttribute('data-has-children') === 'true' : false;

                    // Nếu không có con hoặc đã đến cấp cuối
                    if (!hasChildren || lvl === MAX_DEFAULT_FUNNEL) {
                        break;
                    }
                } else {
                    // Dừng load các cấp sâu hơn nếu không có dữ liệu đường dẫn kế tiếp
                    break;
                }
            } catch (err) {
                console.error('[SKU-UPDATE-FUNNEL] Error initializing level', lvl, err);
                break;
            }
        }
        updateHiddenLocationId();
    }

    async function onFunnelSelectChange(sel) {
        const level = parseInt(sel.dataset.level);
        const selectedId = sel.value;
        const selectedOpt = sel.options[sel.selectedIndex];
        const hasChildren = selectedId ? selectedOpt.getAttribute('data-has-children') === 'true' : false;

        // Ẩn và reset tất cả cấp sâu hơn
        for (let i = level + 1; i <= MAX_DEFAULT_FUNNEL; i++) {
            const step = document.getElementById(`skuFunnelStep${i}`);
            if (step) step.classList.add('d-none');
            const deepSel = document.getElementById(`skuFunnelSelect${i}`);
            if (deepSel) {
                deepSel.value = '';
                deepSel.innerHTML = `<option value="">Chọn ${SKU_FUNNEL_LABELS[i]}</option>`;
            }
        }

        // Nạp cấp tiếp theo nếu có con
        if (selectedId && hasChildren && level < MAX_DEFAULT_FUNNEL) {
            const nextStep = document.getElementById(`skuFunnelStep${level + 1}`);
            const nextSel = document.getElementById(`skuFunnelSelect${level + 1}`);
            if (nextStep && nextSel) {
                nextSel.innerHTML = `<option value=""> Đang tải... </option>`;
                nextStep.classList.remove('d-none');
                try {
                    const data = await fetchLocationData(level + 1, selectedId);
                    nextSel.disabled = false;
                    const ph = `Chọn ${SKU_FUNNEL_LABELS[level + 1]}`;
                    nextSel.innerHTML = data.length === 0
                        ? `<option value="">(Không có dữ liệu)</option>`
                        : `<option value="">${ph}</option>` +
                          data.map(loc => `<option value="${loc.id}" data-name="${escStr(loc.name)}" data-has-children="${loc.hasChildren}">${escStr(loc.name)}</option>`).join('');
                } catch (err) {
                    nextSel.innerHTML = `<option value=""> Lỗi tải dữ liệu </option>`;
                    console.error('[SKU-UPDATE-FUNNEL] Error loading next level', level + 1, err);
                }
            }
        }

        // Cập nhật giá trị vào hidden input
        updateHiddenLocationId();
    }

    function updateHiddenLocationId() {
        let deepestSelectedId = '';
        for (let i = MAX_DEFAULT_FUNNEL; i >= 0; i--) {
            const sel = document.getElementById(`skuFunnelSelect${i}`);
            if (sel && sel.value) {
                deepestSelectedId = sel.value;
                break;
            }
        }
        const locInput = document.getElementById('locationId');
        if (locInput) {
            locInput.value = deepestSelectedId;
        }
    }

    function escStr(str) {
        return String(str || '').replace(/"/g, '&quot;').replace(/'/g, '&#39;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
    }

    // Khởi tạo phễu vị trí
    initUpdateLocationFunnel();

    // Form validation
    const form = document.querySelector("form");
    if (form) {
        form.addEventListener("submit", function (e) {
            const locationIdInput = document.getElementById("locationId");
            if (locationIdInput && !locationIdInput.value) {
                e.preventDefault();
                e.stopPropagation();
                alert("Vui lòng chọn Vị trí lưu kho cho SKU.");
            }
        });
    }
});
