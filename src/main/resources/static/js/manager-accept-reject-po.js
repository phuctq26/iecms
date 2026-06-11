
function handleApprove() {
    Swal.fire({
        title: 'Phê duyệt & Bàn giao đơn',
        text: 'Vui lòng chỉ định nhân viên tiếp nhận đơn hàng này tại kho:',
        icon: 'question',
        input: 'select',

        inputOptions: fetch('/manager/purchase-orders/api/active-staffs')
            .then(response => {
                if (!response.ok) throw new Error('Không thể tải danh sách nhân viên');
                return response.json();
            })
            .then(data => {
                const map = new Map();
                map.set("", "-- Chọn nhân viên tiếp nhận kho --");

                Object.keys(data).forEach(key => {
                    map.set(key, data[key]);
                });
                return map;
            })
            .catch(error => {
                Swal.showValidationMessage(`Lỗi: ${error.message}`);
            }),

        showCancelButton: true,
        confirmButtonColor: '#198754',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Xác nhận & Duyệt',
        cancelButtonText: 'Hủy bỏ',
        customClass: {
            popup: 'animate__animated animate__zoomIn animate__faster'
        },
        inputValidator: (value) => {
            if (!value || value.trim() === "") {
                return 'Bạn bắt buộc phải chỉ định một nhân viên tiếp nhận kho!';
            }
        }
    }).then((result) => {
        if (result.isConfirmed) {
            document.getElementById('formAssignedStaffId').value = result.value;
            const form = document.getElementById('poActionForm');
            form.action = '/manager/purchase-orders/approve';
            form.submit();
        }
    });
}

function handleReject() {
    Swal.fire({
        title: 'Từ chối đơn hàng',
        text: 'Vui lòng nhập lý do từ chối nhập kho (bắt buộc):',
        input: 'textarea',
        inputPlaceholder: 'Nhập lý do tại đây...',
        icon: 'warning',
        showCancelButton: true,
        confirmButtonColor: '#dc3545',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Gửi từ chối',
        cancelButtonText: 'Hủy',
        customClass: {
            popup: 'animate__animated animate__zoomIn animate__faster'
        },
        inputValidator: (value) => {
            if (!value || !value.trim()) {
                return 'Bạn bắt buộc phải nhập lý do từ chối!';
            }
        }
    }).then((result) => {
        if (result.isConfirmed) {
            document.getElementById('formRejectReason').value = result.value.trim();
            const form = document.getElementById('poActionForm');
            form.action = '/manager/purchase-orders/reject';
            form.submit();
        }
    });
}