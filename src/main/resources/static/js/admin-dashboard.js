/**
 * admin-dashboard.js
 * Xử lý các hiệu ứng micro-animation cho trang Dashboard Admin.
 * Không chứa bất kỳ logic nghiệp vụ nào — toàn bộ dữ liệu
 * đã được server render vào DOM trước khi script này chạy.
 */

'use strict';

/* =============================================================
   Count-Up Animation cho KPI values
   ============================================================= */
(function animateKpiValues() {
    const DURATION_MS  = 900;
    const FRAME_RATE   = 60;
    const TOTAL_FRAMES = Math.round((DURATION_MS / 1000) * FRAME_RATE);

    /** Ease-out cubic cho cảm giác "bounce" tự nhiên */
    function easeOutCubic(t) {
        return 1 - Math.pow(1 - t, 3);
    }

    document.querySelectorAll('.kpi-card__value').forEach(function (el) {
        const target = parseInt(el.textContent.trim(), 10);
        if (isNaN(target) || target === 0) return;

        let frame = 0;
        el.textContent = '0';

        const timer = setInterval(function () {
            frame++;
            const progress = easeOutCubic(frame / TOTAL_FRAMES);
            el.textContent  = Math.round(target * progress);

            if (frame >= TOTAL_FRAMES) {
                clearInterval(timer);
                el.textContent = target;   // đảm bảo giá trị cuối chính xác
            }
        }, 1000 / FRAME_RATE);
    });
})();

/* =============================================================
   Sidebar toggle (kế thừa từ sidebar.js nếu chưa khởi tạo)
   ============================================================= */
(function initSidebarBackdrop() {
    const backdrop = document.getElementById('sidebarBackdrop');
    const wrapper  = document.getElementById('appWrapper');
    if (!backdrop || !wrapper) return;

    backdrop.addEventListener('click', function () {
        wrapper.classList.remove('sidebar-open');
    });
})();
