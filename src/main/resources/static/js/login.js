
// Toggle password visibility
function togglePassword() {
    const input = document.getElementById('password');
    const icon = document.getElementById('togglePasswordIcon');
    if (input.type === 'password') {
        input.type = 'text';
        icon.classList.replace('bi-eye', 'bi-eye-slash');
    } else {
        input.type = 'password';
        icon.classList.replace('bi-eye-slash', 'bi-eye');
    }
}
document.addEventListener('DOMContentLoaded', function () {
    const forgotForm = document.getElementById('forgotPasswordForm');
    if (forgotForm) {
        forgotForm.addEventListener('submit', function () {
            const btnSubmit = document.getElementById('btnSubmitForgot');
            if (btnSubmit) {
                // Khóa nút không cho bấm nữa
                btnSubmit.disabled = true;
                // Đổi text để báo hiệu cho user biết hệ thống đang gửi mail
                btnSubmit.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Đang xử lý...';
            }
        });
    }
});