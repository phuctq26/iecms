

function togglePwField(fieldId, btn) {
    const input = document.getElementById(fieldId);
    const icon  = btn.querySelector('i');

    const isHidden = input.type === 'password';
    input.type = isHidden ? 'text' : 'password';

    // Swap between eye / eye-slash Bootstrap Icon classes
    icon.classList.toggle('bi-eye',       !isHidden);
    icon.classList.toggle('bi-eye-slash',  isHidden);
}



document.addEventListener('DOMContentLoaded', function () {
    const form      = document.getElementById('changePasswordForm');
    const newPw     = document.getElementById('newPassword');
    const confirmPw = document.getElementById('confirmPassword');
    const errDiv    = document.getElementById('confirmError');

    // Guard: elements must exist on this page
    if (!form || !newPw || !confirmPw) return;

    function setConfirmError(show) {
        confirmPw.classList.toggle('is-invalid', show);
        if (errDiv) errDiv.classList.toggle('visible', show);
    }

    // Validate on form submit
    form.addEventListener('submit', function (e) {
        if (newPw.value !== confirmPw.value) {
            e.preventDefault();         // Block submission
            setConfirmError(true);
            confirmPw.focus();
        } else {
            setConfirmError(false);     // Clear error on match
        }
    });

    // Clear error as soon as user types a matching value
    confirmPw.addEventListener('input', function () {
        if (confirmPw.value === newPw.value) {
            setConfirmError(false);
        }
    });
});
