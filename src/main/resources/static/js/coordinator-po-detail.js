function confirmCancel() {
    Swal.fire({
        title: 'Xác nhận hủy đơn?',
        text: "Bạn sẽ không thể khôi phục đơn hàng này sau khi hủy!",
        icon: 'warning',
        showCancelButton: true,
        confirmButtonColor: '#d33',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Đồng ý hủy',
        cancelButtonText: 'Quay lại'
    }).then((result) => {
        if (result.isConfirmed) {
            document.getElementById('cancelPoForm').submit();
        }
    });
}