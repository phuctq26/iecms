document.addEventListener('DOMContentLoaded', function() {
    const notifyEl = document.getElementById('notification-data');
    if (notifyEl) {
        const errorMessage = notifyEl.getAttribute('data-error');
        const successMessage = notifyEl.getAttribute('data-success');

        if (errorMessage && errorMessage !== 'null' && errorMessage !== '') {
            Swal.fire({
                icon: 'error',
                title: 'Lỗi!',
                text: errorMessage,
                confirmButtonColor: '#d33'
            });
        }

        if (successMessage && successMessage !== 'null' && successMessage !== '') {
            const Toast = Swal.mixin({
                toast: true,
                position: 'top-end',
                showConfirmButton: false,
                timer: 3000,
                timerProgressBar: true
            });
            Toast.fire({
                icon: 'success',
                title: successMessage
            });
        }
    }
});