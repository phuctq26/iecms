
// function handleApprove() {
//     fetch('/manager/purchase-orders/api/active-staffs')
//         .then(response => {
//             if (!response.ok) throw new Error('Không thể tải danh sách nhân viên');
//             return response.json();
//         })
//         .then(data => {
//             const staffList = Object.keys(data).map(key => ({
//                 id: key,
//                 label: data[key]
//             }));
//
//             const popupHtml = `
//                 <div class="text-start mt-2">
//                     <div class="input-group mb-3 shadow-sm" style="border-radius: 6px; overflow: hidden;">
//                         <span class="input-group-text bg-light border-end-0 text-muted"><i class="fa-solid fa-magnifying-glass"></i></span>
//                         <input type="text" id="swalStaffSearch" class="form-control border-start-0 ps-1" placeholder="Nhập tên hoặc email để tìm nhanh...">
//                     </div>
//
//                     <div id="swalStaffContainer" class="border rounded p-2 bg-light" style="max-height: 200px; overflow-y: auto;">
//                         ${renderStaffList(staffList)}
//                     </div>
//                 </div>
//             `;
//
//             Swal.fire({
//                 title: 'Phê duyệt & Bàn giao đơn',
//                 text: 'Vui lòng chỉ định nhân viên tiếp nhận đơn hàng này tại kho:',
//                 icon: 'question',
//                 html: popupHtml,
//                 showCancelButton: true,
//                 confirmButtonColor: '#198754',
//                 cancelButtonColor: '#6c757d',
//                 confirmButtonText: 'Xác nhận & Duyệt',
//                 cancelButtonText: 'Hủy bỏ',
//                 customClass: {
//                     popup: 'animate__animated animate__zoomIn animate__faster'
//                 },
//                 didOpen: () => {
//                     const searchInput = document.getElementById('swalStaffSearch');
//                     searchInput.focus();
//
//                     searchInput.addEventListener('input', (e) => {
//                         const keyword = e.target.value.toLowerCase().trim();
//                         const filtered = staffList.filter(staff =>
//                             staff.label.toLowerCase().includes(keyword)
//                         );
//                         document.getElementById('swalStaffContainer').innerHTML = renderStaffList(filtered);
//                     });
//                 },
//
//                 preConfirm: () => {
//                     const selectedStaff = document.querySelector('input[name="swalSelectedStaff"]:checked');
//                     if (!selectedStaff) {
//                         Swal.showValidationMessage('Bạn bắt buộc phải chỉ định một nhân viên tiếp nhận kho!');
//                         return false;
//                     }
//                     return selectedStaff.value;
//                 }
//             }).then((result) => {
//                 if (result.isConfirmed) {
//                     document.getElementById('formAssignedStaffId').value = result.value;
//                     const form = document.getElementById('poActionForm');
//                     form.action = '/manager/purchase-orders/approve';
//                     form.submit();
//                 }
//             });
//         })
//         .catch(error => {
//             Swal.fire({
//                 title: 'Lỗi hệ thống',
//                 text: error.message,
//                 icon: 'error',
//                 confirmButtonColor: '#dc3545'
//             });
//         });
// }
function handleApprove() {
    Swal.fire({
        title: 'Xác nhận phê duyệt đơn',
        text: 'Bạn có chắc chắn muốn phê duyệt đơn nhập kho (PO) này không?',
        icon: 'question',
        showCancelButton: true,
        confirmButtonColor: '#198754',
        cancelButtonColor: '#6c757d',
        confirmButtonText: 'Xác nhận & Duyệt',
        cancelButtonText: 'Hủy bỏ',
        customClass: {
            popup: 'animate__animated animate__zoomIn animate__faster'
        }
    }).then((result) => {
        if (result.isConfirmed) {
            const form = document.getElementById('poActionForm');

            form.action = '/manager/purchase-orders/approve';
            form.submit();
        }
    });
}

function renderStaffList(list) {
    if (list.length === 0) {
        return `<div class="text-muted text-center py-3 fs-6">Không tìm thấy nhân viên nào phù hợp.</div>`;
    }

    return list.map(staff => `
        <label class="d-flex align-items-center gap-3 p-2 mb-1 rounded bg-white border cursor-pointer hover-shadow" style="cursor: pointer; transition: all 0.2s;">
            <input type="radio" name="swalSelectedStaff" value="${staff.id}" class="form-check-input m-0 ms-1" style="transform: scale(1.1);">
            <div class="text-dark fw-medium" style="font-size: 0.95rem;">${staff.label}</div>
        </label>
    `).join('');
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
        confirmButtonText: 'Từ chối',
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

document.addEventListener('DOMContentLoaded', function() {
    const rows = document.querySelectorAll('.clickable-row');

    rows.forEach(row => {
        row.addEventListener('click', function() {
            const url = this.getAttribute('data-href');
            if (url) {
                window.location.href = url;
            }
        });
    });
});