function togglePwField(fieldId, btn) {
    const input = document.getElementById(fieldId);
    const icon = btn.querySelector('i');

    const isHidden = input.type === 'password';
    input.type = isHidden ? 'text' : 'password';

    // Swap between eye / eye-slash Bootstrap Icon classes
    icon.classList.toggle('bi-eye', !isHidden);
    icon.classList.toggle('bi-eye-slash', isHidden);

}

document.addEventListener('DOMContentLoaded', function () {
    const changePasswordForm = document.getElementById('changePasswordForm');
    if (changePasswordForm) {
        changePasswordForm.addEventListener('submit', function () {
            const btnSubmit = document.getElementById('submitBtn');
            if (btnSubmit) {
                // Khóa nút không cho bấm nữa
                btnSubmit.disabled = true;
                // Đổi text để báo hiệu cho user biết hệ thống đang xử lý
                btnSubmit.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Đang xử lý...';
            }
        });
    }

    const profileForm = document.getElementById('profileUpdateForm');
    if (profileForm) {
        profileForm.addEventListener('submit', function () {
            const btnSubmit = document.getElementById('btnSaveProfile');
            if (btnSubmit) {
                // Khóa nút không cho bấm nữa
                btnSubmit.disabled = true;
                // Đổi text để báo hiệu cho user biết hệ thống đang xử lý
                btnSubmit.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Đang xử lý...';
            }
        });
    }
});

