
document.addEventListener('DOMContentLoaded', function() {
    // Lấy các thẻ HTML cần thiết
    const searchInput = document.getElementById('searchQuery');
    const btnFilter = document.getElementById('btnFilter');
    const btnResetFilter = document.getElementById('btnResetFilter');
    const supplierRows = document.querySelectorAll('.supplier-row');
    const tableBody = document.querySelector('.table-card-custom tbody');

    // Hàm xử lý tìm kiếm
    function performSearch() {
        const query = searchInput.value.toLowerCase().trim();
        let hasVisibleRow = false;

        // Lặp qua từng nhà cung cấp trên bảng
        supplierRows.forEach(row => {
            // Đọc dữ liệu từ thuộc tính data-search (chứa mã + tên)
            const searchData = row.getAttribute('data-search').toLowerCase();

            // Nếu dữ liệu có chứa từ khóa thì hiện, ngược lại thì ẩn đi
            if (searchData.includes(query)) {
                row.style.display = ''; // Hiển thị lại
                hasVisibleRow = true;
            } else {
                row.style.display = 'none'; // Ẩn đi
            }
        });

        // Xử lý thông báo khi không tìm thấy nhà cung cấp nào
        let noResultRow = document.getElementById('noResultRow');
        if (!hasVisibleRow) {
            if (!noResultRow) {
                // Lần đầu chưa có thì tạo dòng thông báo
                noResultRow = document.createElement('tr');
                noResultRow.id = 'noResultRow';
                tableBody.appendChild(noResultRow);
            }
            noResultRow.innerHTML = `<td colspan="6" class="text-center py-4 text-danger fw-semibold">Không tìm thấy nhà cung cấp nào phù hợp với từ khóa "${searchInput.value}"</td>`;
            noResultRow.style.display = '';
        } else if (noResultRow) {
            // Nếu có kết quả thì ẩn thông báo đi
            noResultRow.style.display = 'none';
        }
    }

    // 1. Khi người dùng click nút "Tìm kiếm"
    if (btnFilter) {
        btnFilter.addEventListener('click', performSearch);
    }

    // 2. (Tùy chọn thêm) Hỗ trợ tìm kiếm nhanh khi nhấn phím Enter trên bàn phím
    if (searchInput) {
        searchInput.addEventListener('keypress', function(e) {
            if (e.key === 'Enter') {
                e.preventDefault(); // Ngăn form tải lại trang
                performSearch();
            }
        });
    }

    // 3. Khi người dùng click nút "Reset"
    if (btnResetFilter) {
        btnResetFilter.addEventListener('click', function(e) {
            e.preventDefault();
            searchInput.value = ''; // Xóa ô tìm kiếm
            performSearch(); // Cập nhật hiển thị lại toàn bộ
        });
    }
});