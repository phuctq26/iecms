document.addEventListener("DOMContentLoaded", function() {
    const statusFilterSelect = document.getElementById('orderStatusFilter');
    const rows = Array.from(document.querySelectorAll('.order-row'));
    let currentCategory = 'all';
    let currentPage = 1;
    const itemsPerPage = 8; // Giới hạn 8 dòng 1 trang

    // Tự động tạo thẻ HTML chứa các nút phân trang
    const tableContainer = document.querySelector('.table-responsive');
    const paginationWrapper = document.createElement('div');
    paginationWrapper.className = 'd-flex justify-content-end p-3 border-top bg-white';
    paginationWrapper.innerHTML = `
        <nav aria-label="Page navigation">
            <ul class="pagination pagination-sm mb-0 shadow-sm" id="pagination-ul">
            </ul>
        </nav>
    `;
    tableContainer.parentElement.appendChild(paginationWrapper);
    const paginationUl = document.getElementById('pagination-ul');

    function renderTable() {
        // Lọc dữ liệu theo tab (Tất cả, Chờ duyệt...)
        const filteredRows = rows.filter(row => {
            return currentCategory === 'all' || row.classList.contains('cat-' + currentCategory);
        });

        // Tính toán tổng số trang
        const totalPages = Math.ceil(filteredRows.length / itemsPerPage) || 1;
        if (currentPage > totalPages) currentPage = totalPages;

        const startIndex = (currentPage - 1) * itemsPerPage;
        const endIndex = startIndex + itemsPerPage;

        // Ẩn tất cả các dòng
        rows.forEach(row => { row.style.display = 'none'; });

        // Hiện 8 dòng thuộc trang hiện tại
        for (let i = startIndex; i < endIndex && i < filteredRows.length; i++) {
            filteredRows[i].style.display = '';
        }

        // Gọi hàm vẽ lại thanh phân trang
        renderPagination(totalPages);
    }

    // Hàm chuyên lo việc vẽ các nút bấm chuyển trang
    function renderPagination(totalPages) {
        paginationUl.innerHTML = '';

        // --- 1. Nút Đầu tiên (First <<) ---
        const firstLi = document.createElement('li');
        firstLi.className = `page-item ${currentPage === 1 ? 'disabled' : ''}`;
        firstLi.innerHTML = `<button class="page-link shadow-none" title="Trang đầu">&laquo;</button>`;
        firstLi.addEventListener('click', (e) => {
            e.preventDefault();
            if (currentPage > 1) {
                currentPage = 1;
                renderTable();
            }
        });
        paginationUl.appendChild(firstLi);

        // --- 2. Nút Trang trước (Prev <) ---
        const prevLi = document.createElement('li');
        prevLi.className = `page-item ${currentPage === 1 ? 'disabled' : ''}`;
        prevLi.innerHTML = `<button class="page-link shadow-none" title="Trang trước">&lsaquo;</button>`;
        prevLi.addEventListener('click', (e) => {
            e.preventDefault();
            if (currentPage > 1) {
                currentPage--;
                renderTable();
            }
        });
        paginationUl.appendChild(prevLi);

        // --- 3. Thông tin Trang hiện tại (THAY THẾ CHO CÁC NÚT SỐ DÀI THÒNG LÒNG) ---
        const infoLi = document.createElement('li');
        infoLi.className = 'page-item disabled';
        // Dùng fw-500 để bôi đậm nhẹ chữ và text-dark để dễ đọc
        infoLi.innerHTML = `<span class="page-link shadow-none text-dark fw-500">Trang ${currentPage} / ${totalPages}</span>`;
        paginationUl.appendChild(infoLi);

        // --- 4. Nút Trang kế tiếp (Next >) ---
        const nextLi = document.createElement('li');
        nextLi.className = `page-item ${currentPage === totalPages ? 'disabled' : ''}`;
        nextLi.innerHTML = `<button class="page-link shadow-none" title="Trang sau">&rsaquo;</button>`;
        nextLi.addEventListener('click', (e) => {
            e.preventDefault();
            if (currentPage < totalPages) {
                currentPage++;
                renderTable();
            }
        });
        paginationUl.appendChild(nextLi);

        // --- 5. Nút Cuối cùng (Last >>) ---
        const lastLi = document.createElement('li');
        lastLi.className = `page-item ${currentPage === totalPages ? 'disabled' : ''}`;
        lastLi.innerHTML = `<button class="page-link shadow-none" title="Trang cuối">&raquo;</button>`;
        lastLi.addEventListener('click', (e) => {
            e.preventDefault();
            if (currentPage < totalPages) {
                currentPage = totalPages;
                renderTable();
            }
        });
        paginationUl.appendChild(lastLi);
    }

    // Xử lý sự kiện khi đổi tùy chọn trong Dropdown
    if (statusFilterSelect) {
        statusFilterSelect.addEventListener('change', function() {
            // Lấy thẳng value (all, pending, processing,...) từ option đang chọn
            currentCategory = this.value;

            // Đưa về trang 1 và render lại bảng
            currentPage = 1;
            renderTable();
        });
    }

    // Chạy lần đầu tiên
    renderTable();
});

// ==========================================
// PHÂN TRANG CHO BẢNG "SẢN PHẨM TỒN KHO THẤP"
// ==========================================
const lowStockRows = Array.from(document.querySelectorAll('.low-stock-row'));
const lowStockPaginationUl = document.getElementById('low-stock-pagination-ul');
let currentLowStockPage = 1;
const lowStockItemsPerPage = 5; // Cắt đúng 5 sản phẩm mỗi trang

function renderLowStockTable() {
    if (!lowStockPaginationUl) return;

    const totalPages = Math.ceil(lowStockRows.length / lowStockItemsPerPage) || 1;
    if (currentLowStockPage > totalPages) currentLowStockPage = totalPages;

    const startIndex = (currentLowStockPage - 1) * lowStockItemsPerPage;
    const endIndex = startIndex + lowStockItemsPerPage;

    // Ẩn tất cả
    lowStockRows.forEach(row => { row.style.display = 'none'; });

    // Hiện 5 dòng thuộc trang hiện tại
    for (let i = startIndex; i < endIndex && i < lowStockRows.length; i++) {
        lowStockRows[i].style.display = '';
    }

    renderLowStockPagination(totalPages);
}

function renderLowStockPagination(totalPages) {
    lowStockPaginationUl.innerHTML = '';
    if (lowStockRows.length === 0) return;

    // Nút First
    const firstLi = document.createElement('li');
    firstLi.className = `page-item ${currentLowStockPage === 1 ? 'disabled' : ''}`;
    firstLi.innerHTML = `<button class="page-link shadow-none">&laquo;</button>`;
    firstLi.addEventListener('click', (e) => { e.preventDefault(); if(currentLowStockPage > 1) { currentLowStockPage = 1; renderLowStockTable(); } });
    lowStockPaginationUl.appendChild(firstLi);

    // Nút Prev
    const prevLi = document.createElement('li');
    prevLi.className = `page-item ${currentLowStockPage === 1 ? 'disabled' : ''}`;
    prevLi.innerHTML = `<button class="page-link shadow-none">&lsaquo;</button>`;
    prevLi.addEventListener('click', (e) => { e.preventDefault(); if(currentLowStockPage > 1) { currentLowStockPage--; renderLowStockTable(); } });
    lowStockPaginationUl.appendChild(prevLi);

    // Thông tin Trang X / Y
    const infoLi = document.createElement('li');
    infoLi.className = 'page-item disabled';
    infoLi.innerHTML = `<span class="page-link shadow-none text-dark fw-500">Trang ${currentLowStockPage} / ${totalPages}</span>`;
    lowStockPaginationUl.appendChild(infoLi);

    // Nút Next
    const nextLi = document.createElement('li');
    nextLi.className = `page-item ${currentLowStockPage === totalPages ? 'disabled' : ''}`;
    nextLi.innerHTML = `<button class="page-link shadow-none">&rsaquo;</button>`;
    nextLi.addEventListener('click', (e) => { e.preventDefault(); if(currentLowStockPage < totalPages) { currentLowStockPage++; renderLowStockTable(); } });
    lowStockPaginationUl.appendChild(nextLi);

    // Nút Last
    const lastLi = document.createElement('li');
    lastLi.className = `page-item ${currentLowStockPage === totalPages ? 'disabled' : ''}`;
    lastLi.innerHTML = `<button class="page-link shadow-none">&raquo;</button>`;
    lastLi.addEventListener('click', (e) => { e.preventDefault(); if(currentLowStockPage < totalPages) { currentLowStockPage = totalPages; renderLowStockTable(); } });
    lowStockPaginationUl.appendChild(lastLi);
}

// Kích hoạt
renderLowStockTable();