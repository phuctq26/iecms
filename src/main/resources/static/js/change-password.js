function togglePwField(fieldId, btn) {
    const input = document.getElementById(fieldId);
    const icon  = btn.querySelector('i');

    const isHidden = input.type === 'password';
    input.type = isHidden ? 'text' : 'password';

    // Swap between eye / eye-slash Bootstrap Icon classes
    icon.classList.toggle('bi-eye',       !isHidden);
    icon.classList.toggle('bi-eye-slash',  isHidden);
}



