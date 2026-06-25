document.addEventListener("DOMContentLoaded", function() {
    const filterBtns = document.querySelectorAll('.card-header .btn-group .btn');
    const rows = document.querySelectorAll('.order-row');

    filterBtns.forEach((btn, index) => {
        btn.addEventListener('click', () => {
            // Xóa active hiện tại, gán active cho nút vừa bấm
            filterBtns.forEach(b => b.classList.remove('active'));
            btn.classList.add('active');

            // Xác định loại trạng thái cần hiển thị
            let targetCat = 'all';
            if (index === 1) targetCat = 'pending';
            else if (index === 2) targetCat = 'processing';

            // Lọc các dòng (row)
            rows.forEach(row => {
                if (targetCat === 'all' || row.classList.contains('cat-' + targetCat)) {
                    row.style.display = '';
                } else {
                    row.style.display = 'none';
                }
            });
        });
    });
});