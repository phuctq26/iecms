document.addEventListener("DOMContentLoaded", function() {
    // --- 1. LOGIC TÌM KIẾM VÀ LỌC NHÀ CUNG CẤP ---
    const searchQuery = document.getElementById("searchQuery");
    const btnFilter = document.getElementById("btnFilter");
    const btnResetFilter = document.getElementById("btnResetFilter");
    const supplierRows = document.querySelectorAll(".supplier-row");

    function applyFilters() {
        const query = searchQuery.value.trim().toLowerCase();

        supplierRows.forEach(row => {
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
        btnResetFilter.addEventListener("click", function() {
            setTimeout(() => {
                searchQuery.value = "";
                supplierRows.forEach(row => row.style.display = "");
            }, 50);
        });
    }
    if (searchQuery) {
        searchQuery.addEventListener("keyup", function(event) {
            if (event.key === "Enter") {
                applyFilters();
            }
        });
    }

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