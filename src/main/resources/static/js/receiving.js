/* IECMS WMS - Staff PO Receiving Custom JS */

document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("receivingForm");
    if (form) {
        form.addEventListener("submit", function (event) {
            const submitBtn = form.querySelector("button[type='submit']");
            if (submitBtn) {
                // Thay đổi hiển thị nút submit thành trạng thái đang xử lý
                submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Đang xử lý...';
                setTimeout(() => {
                    submitBtn.disabled = true;
                }, 0);
            }
        });
    }
});
