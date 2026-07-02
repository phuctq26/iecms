document.addEventListener("DOMContentLoaded", function() {
    // ==========================================
    // 1. LOGIC TÌM KIẾM ĐỐI TÁC
    // ==========================================
    const searchQuery = document.getElementById("searchQuery");
    const btnFilter = document.getElementById("btnFilter");
    const btnResetFilter = document.getElementById("btnResetFilter");
    const partnerRows = document.querySelectorAll(".partner-row");

    function applyFilters() {
        const query = searchQuery.value.trim().toLowerCase();
        let hasVisibleRow = false;

        partnerRows.forEach(row => {
            // Lấy dữ liệu an toàn tránh lỗi
            const dataSearch = row.getAttribute("data-search");
            const rowSearch = dataSearch ? dataSearch.toLowerCase() : "";
            const matchesQuery = query === "" || rowSearch.includes(query);

            if (matchesQuery) {
                row.style.display = "";
                hasVisibleRow = true; // Đánh dấu có ít nhất 1 dòng hiển thị
            } else {
                row.style.display = "none";
            }
        });

        // Xử lý thông báo "Không tìm thấy" chuyên nghiệp
        let noResultRow = document.getElementById('noResultRow');
        const tableBody = document.querySelector('#partnersTable tbody');

        if (!hasVisibleRow && tableBody) {
            if (!noResultRow) {
                noResultRow = document.createElement('tr');
                noResultRow.id = 'noResultRow';
                tableBody.appendChild(noResultRow);
            }
            noResultRow.innerHTML = `<td colspan="6" class="text-center py-4 text-danger fw-semibold">Không tìm thấy đối tác nào phù hợp với từ khóa "${searchQuery.value}"</td>`;
            noResultRow.style.display = '';
        } else if (noResultRow) {
            noResultRow.style.display = 'none';
        }
    }

    if (btnFilter) btnFilter.addEventListener("click", applyFilters);

    if (btnResetFilter) {
        btnResetFilter.addEventListener("click", function(e) {
            // Ngăn chặn trình duyệt tự động xóa form ngay lập tức gây lỗi logic
            e.preventDefault();
            searchQuery.value = "";
            applyFilters();
        });
    }

    if (searchQuery) {
        searchQuery.addEventListener("keyup", function(event) {
            if (event.key === "Enter") {
                applyFilters();
            }
        });
    }
});