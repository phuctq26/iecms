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

        partnerRows.forEach(row => {
            const rowSearch = row.getAttribute("data-search").toLowerCase();
            const matchesQuery = query === "" || rowSearch.includes(query);

            if (matchesQuery) {
                row.style.display = "";
            } else {
                row.style.display = "none";
            }
        });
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

    // ==========================================
    // 2. LOGIC GIẢ LẬP FORM (Dành cho bản tĩnh)
    // ==========================================
    const forms = document.querySelectorAll("form");
    forms.forEach(form => {
        // Bỏ qua form tìm kiếm và form đăng nhập
        if (form.id === 'staticLoginForm' || form.id === 'partnerSearchForm') return;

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
                <div class="toast show align-items-center text-white bg-success border-0" role="alert">
                    <div class="d-flex">
                        <div class="toast-body">
                            <i class="bi bi-check-circle-fill me-2"></i> Thao tác giả lập thành công!
                        </div>
                        <button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button>
                    </div>
                </div>
            `;
            document.body.appendChild(toastContainer);
            setTimeout(() => { toastContainer.remove(); }, 3000);
        });
    });
});