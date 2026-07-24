document.addEventListener('DOMContentLoaded', function () {
    const PAGE_SIZE = 5;
    let currentPage = 1;
    let matchingRows = [];

    const searchInput     = document.getElementById('searchQuery');
    const btnFilter       = document.getElementById('btnFilter');
    const btnResetFilter  = document.getElementById('btnResetFilter');
    const allRows         = Array.from(document.querySelectorAll('.supplier-row'));
    const tableBody       = document.querySelector('#suppliersTable tbody');
    const paginationUl    = document.getElementById('supplierPaginationUl');

    // ── 1. LỌC & PHÂN TRANG ─────────────────────────────────────────────
    function applyFilters() {
        const query = searchInput.value.toLowerCase().trim();
        matchingRows = allRows.filter(row => {
            const searchData = (row.getAttribute('data-search') || '').toLowerCase();
            return searchData.includes(query);
        });
        currentPage = 1;
        renderPage();
    }

    function renderPage() {
        // Ẩn tất cả
        allRows.forEach(r => r.style.display = 'none');

        // Xóa dòng "không tìm thấy" cũ (nếu có)
        const noResultRow = document.getElementById('noResultRow');
        if (noResultRow) noResultRow.remove();

        if (matchingRows.length === 0) {
            const tr = document.createElement('tr');
            tr.id = 'noResultRow';
            tr.innerHTML = `<td colspan="6" class="text-center py-4 text-danger fw-semibold">
                Không tìm thấy nhà cung cấp nào phù hợp với từ khóa "${searchInput.value}"
            </td>`;
            tableBody.appendChild(tr);
        } else {
            const start = (currentPage - 1) * PAGE_SIZE;
            const end   = start + PAGE_SIZE;
            matchingRows.slice(start, end).forEach(r => r.style.display = '');
        }

        renderPagination();
    }

    // ── 2. PHÂN TRANG UI ────────────────────────────────────────────────
    function renderPagination() {
        if (!paginationUl) return;
        const totalPages = Math.max(1, Math.ceil(matchingRows.length / PAGE_SIZE));
        paginationUl.innerHTML = '';

        // Nút «« đầu
        paginationUl.appendChild(makeBtn('&laquo;', 1, currentPage === 1));
        // Nút ‹ trước
        paginationUl.appendChild(makeBtn('&lsaquo;', currentPage - 1, currentPage === 1));

        // Số trang (hiển thị tối đa 5 nút liên tiếp)
        const range = pageRange(currentPage, totalPages);
        range.forEach(p => {
            const li = document.createElement('li');
            li.className = 'page-item' + (p === currentPage ? ' active' : '');
            li.innerHTML = `<button class="page-link" type="button">${p}</button>`;
            li.querySelector('button').addEventListener('click', () => goTo(p));
            paginationUl.appendChild(li);
        });

        // Nút › sau
        paginationUl.appendChild(makeBtn('&rsaquo;', currentPage + 1, currentPage === totalPages));
        // Nút »» cuối
        paginationUl.appendChild(makeBtn('&raquo;', totalPages, currentPage === totalPages));

        // Hiện/ẩn khu phân trang
        paginationUl.closest('.pagination-wrapper').style.display =
            matchingRows.length > PAGE_SIZE ? '' : 'none';
    }

    function makeBtn(label, targetPage, disabled) {
        const li = document.createElement('li');
        li.className = 'page-item' + (disabled ? ' disabled' : '');
        li.innerHTML = `<button class="page-link" type="button">${label}</button>`;
        if (!disabled) li.querySelector('button').addEventListener('click', () => goTo(targetPage));
        return li;
    }

    function goTo(page) {
        const totalPages = Math.ceil(matchingRows.length / PAGE_SIZE);
        currentPage = Math.max(1, Math.min(page, totalPages));
        renderPage();
    }

    function pageRange(current, total) {
        const delta = 2;
        const left  = Math.max(1, current - delta);
        const right = Math.min(total, current + delta);
        const pages = [];
        for (let i = left; i <= right; i++) pages.push(i);
        return pages;
    }

    // ── 3. EVENT LISTENERS ──────────────────────────────────────────────
    if (btnFilter)      btnFilter.addEventListener('click', applyFilters);
    if (btnResetFilter) btnResetFilter.addEventListener('click', e => {
        e.preventDefault();
        searchInput.value = '';
        applyFilters();
    });
    if (searchInput)    searchInput.addEventListener('keypress', e => {
        if (e.key === 'Enter') { e.preventDefault(); applyFilters(); }
    });

    // Khởi tạo lần đầu
    applyFilters();
});