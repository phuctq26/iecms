/* =============================================================
   IECMS WMS — Inventory Check List Script (inventorycheck-list.js)
   ============================================================= */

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

document.addEventListener("DOMContentLoaded", function () {

    // ── Auto-submit bộ lọc khi thay đổi select ──
    const filterForm = document.getElementById("checkFilterForm");
    const statusSelect = document.getElementById("statusFilter");
    const zoneSelect = document.getElementById("zoneFilter");
    const typeSelect = document.getElementById("typeFilter");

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

    if (typeSelect) {
        typeSelect.addEventListener("change", function () {
            if (filterForm) filterForm.submit();
        });
    }

    // ── Xoá bộ lọc: reset về trang gốc ──
    const clearBtn = document.getElementById("clearFilterBtn");
    if (clearBtn) {
        clearBtn.addEventListener("click", function () {
            if (window.location.pathname.includes("/list/pending")) {
                window.location.href = "/manager/inventorycheck/list/pending";
            } else {
                window.location.href = "/manager/inventorycheck/list";
            }
        });
    }

    // ── Tự động ẩn toast sau 4 giây ──
    const toasts = document.querySelectorAll(".toast-custom");
    toasts.forEach(function (toast) {
        setTimeout(function () {
            closeToast(toast.id);
        }, 4000);
    });
});
