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
    const toasts = document.querySelectorAll(".toast-custom");
    toasts.forEach(function (toast) {
        setTimeout(function () {
            closeToast(toast.id);
        }, 4000);
    });
});