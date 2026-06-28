/* =============================================================
   IECMS WMS — Inventory Check List Script (inventorycheck-list.js)
   ============================================================= */

document.addEventListener("DOMContentLoaded", function () {

    // ── Auto-submit bộ lọc khi thay đổi select ──
    const filterForm  = document.getElementById("checkFilterForm");
    const statusSelect = document.getElementById("statusFilter");
    const zoneSelect   = document.getElementById("zoneFilter");

    if (statusSelect) {
        statusSelect.addEventListener("change", function () {
            if (filterForm) filterForm.submit();
        });
    }

    if (zoneSelect) {
        zoneSelect.addEventListener("change", function () {
            if (filterForm) filterForm.submit();
        });
    }

    // ── Xoá bộ lọc: reset về trang gốc ──
    const clearBtn = document.getElementById("clearFilterBtn");
    if (clearBtn) {
        clearBtn.addEventListener("click", function () {
            window.location.href = "/manager/inventorycheck/list";
        });
    }

    // ── Tự động ẩn alert flash sau 4 giây ──
    const alerts = document.querySelectorAll(".ic-flash-alert");
    alerts.forEach(function (el) {
        setTimeout(function () {
            el.classList.remove("show");
            el.classList.add("fade");
            setTimeout(function () { el.remove(); }, 300);
        }, 4000);
    });
    function closeToast(toastId) {
        const toast = document.getElementById(toastId);
        if (toast) {
            toast.style.transition = "opacity 0.3s ease, transform 0.3s ease";
            toast.style.opacity = "0";
            toast.style.transform = "translateX(100px)";
            setTimeout(() => { if (toast.parentNode) toast.parentNode.removeChild(toast); }, 300);
        }
    }
});
