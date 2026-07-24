/**
 * manager-product-detail.js
 * Quản lý thông báo toast cho trang Chi tiết Sản phẩm
 */
document.addEventListener("DOMContentLoaded", function () {
    const toasts = document.querySelectorAll(".toast-custom");
    toasts.forEach(toast => {
        setTimeout(() => {
            if (document.getElementById(toast.id)) {
                closeToast(toast.id);
            }
        }, 5000);
    });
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
