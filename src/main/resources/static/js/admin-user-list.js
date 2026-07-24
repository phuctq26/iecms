/**
 * admin-user-list.js
 * Logic cho trang Danh sách Tài khoản Admin (/admin/users)
 * Bao gồm: Lock / Unlock confirmation modal
 */

document.addEventListener('DOMContentLoaded', function () {

    /* ============================================================
       LOCK / UNLOCK MODAL
       ============================================================ */
    const lockModalEl    = document.getElementById('lockModal');
    const lockModalIcon  = document.getElementById('lockModalIcon');
    const lockModalWrap  = document.getElementById('lockModalIconWrap');
    const lockModalTitle = document.getElementById('lockModalLabel');
    const lockModalText  = document.getElementById('lockModalText');
    const lockConfirmBtn = document.getElementById('lockConfirmBtn');
    const lockForm       = document.getElementById('lockForm');
    const lockUserIdEl   = document.getElementById('lockUserId');

    const lockModal = lockModalEl ? new bootstrap.Modal(lockModalEl) : null;

    /** Gọi khi nhấn nút khoá/mở khoá trên mỗi row */
    document.querySelectorAll('.btn-lock-toggle').forEach(function (btn) {
        btn.addEventListener('click', function () {
            const userId   = this.dataset.id;
            const userName = this.dataset.name;
            const isActive = this.dataset.active === 'true';

            // Cập nhật lockUserId và action của form
            if (lockUserIdEl) lockUserIdEl.value = userId;
            if (lockForm) lockForm.action = '/admin/users/' + userId + '/toggle-status';

            if (isActive) {
                // --- Đang ACTIVE → sắp KHOÁ ---
                lockModalWrap.className  = 'lock-modal-icon lock-modal-icon--lock';
                lockModalIcon.className  = 'bi bi-lock-fill';
                lockModalTitle.textContent = 'Khóa tài khoản';
                lockModalText.innerHTML  =
                    'Bạn đang chuẩn bị khóa tài khoản của <strong>' + userName + '</strong>.' +
                    '<br>Sau khi khóa, tài khoản này sẽ <strong>không thể đăng nhập</strong> vào hệ thống.';
                lockConfirmBtn.className = 'btn btn-warning text-white';
                lockConfirmBtn.textContent = 'Khóa tài khoản';
            } else {
                // --- Đang INACTIVE → sắp MỞ KHOÁ ---
                lockModalWrap.className  = 'lock-modal-icon lock-modal-icon--unlock';
                lockModalIcon.className  = 'bi bi-unlock-fill';
                lockModalTitle.textContent = 'Mở khóa tài khoản';
                lockModalText.innerHTML  =
                    'Bạn đang chuẩn bị mở khóa tài khoản của <strong>' + userName + '</strong>.' +
                    '<br>Tài khoản sẽ được khôi phục quyền truy cập vào hệ thống.';
                lockConfirmBtn.className = 'btn btn-success';
                lockConfirmBtn.textContent = 'Mở khóa tài khoản';
            }

            if (lockModal) lockModal.show();
        });
    });

    /* ============================================================
       CLEAR FILTERS
       ============================================================ */
    window.clearFilters = function () {
        const keyword = document.getElementById('searchQuery');
        const role = document.getElementById('roleFilterForm');
        const status = document.getElementById('statusFilterForm');
        if (keyword) keyword.value = '';
        if (role) role.value = '';
        if (status) status.value = '';
        const form = keyword ? keyword.form : document.querySelector('form');
        if (form) form.submit();
    };

    /* ============================================================
       TOAST AUTOMATIC CLOSE
       ============================================================ */
    const toasts = document.querySelectorAll('.toast-custom');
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
