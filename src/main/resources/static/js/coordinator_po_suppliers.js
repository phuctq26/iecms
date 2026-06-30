document.addEventListener("DOMContentLoaded", function() {


    // --- 2. LOGIC GIẢ LẬP FORM (Dành cho bản Preview) ---
    const forms = document.querySelectorAll("form");
    forms.forEach(form => {
        if (form.id === 'staticLoginForm') return;
        form.addEventListener("submit", function(e) {
            e.preventDefault();

            // Check if it is a logout form
            const isLogout = form.action.includes('logout') ||
                form.outerHTML.includes('logout') ||
                (e.submitter && e.submitter.textContent.includes('Đăng xuất'));
            if (isLogout) {
                window.location.href = "login.html?logout";
                return;
            }

            if (form.checkValidity && !form.checkValidity()) {
                form.classList.add("was-validated");
                return;
            }

            // Show Toast
            const toastContainer = document.createElement("div");
            toastContainer.className = "position-fixed top-0 end-0 p-3";
            toastContainer.style.zIndex = "9999";
            toastContainer.innerHTML = `
            <div class="toast show align-items-center text-white bg-success border-0" role="alert" aria-live="assertive" aria-atomic="true">
                <div class="d-flex">
                    <div class="toast-body">
                        <i class="bi bi-check-circle-fill me-2"></i> Thao tác giả lập thành công! (Dữ liệu tĩnh không lưu lên máy chủ)
                    </div>
                    <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast" aria-label="Close"></button>
                </div>
            </div>
            `;
            document.body.appendChild(toastContainer);
            setTimeout(() => { toastContainer.remove(); }, 3000);

            // Redirect back to matching list page
            setTimeout(() => {
                const currentUrl = window.location.href;
                if (currentUrl.includes("user-form")) { window.location.href = "admin-users.html"; }
                else if (currentUrl.includes("product-form")) { window.location.href = "manager-products.html"; }
                else if (currentUrl.includes("sku-form")) { window.location.href = "manager-skus.html"; }
                else if (currentUrl.includes("supplier-form")) { window.location.href = "manager-suppliers.html"; }
                else if (currentUrl.includes("partner-form")) { window.location.href = "manager-partners.html"; }
                else if (currentUrl.includes("change-password")) { window.location.href = "manager-dashboard.html"; }
                else if (currentUrl.includes("po-create")) { window.location.href = "coordinator-po-list.html"; }
                else if (currentUrl.includes("so-create")) { window.location.href = "coordinator-so-list.html"; }
                else if (currentUrl.includes("check-create")) { window.location.href = "manager-check-list.html"; }
                else if (currentUrl.includes("so-picking")) { window.location.href = "staff-so-picking.html"; }
                else if (currentUrl.includes("so-exception")) { window.location.href = "manager-so-exception.html"; }
            }, 1000);
        });
    });
});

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
            noResultRow.innerHTML = `<td colspan="5" class="text-center py-4 text-danger fw-semibold">Không tìm thấy nhà cung cấp nào phù hợp với từ khóa "${searchInput.value}"</td>`;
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