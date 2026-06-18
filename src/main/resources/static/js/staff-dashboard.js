/* =============================================================
   IECMS WMS — Staff Dashboard Interactions (staff-dashboard.js)
   ============================================================= */

document.addEventListener("DOMContentLoaded", function() {
    // Handling forms for static demo simulation
    const forms = document.querySelectorAll("form");
    forms.forEach(form => {
        if (form.id === 'staticLoginForm') return;
        form.addEventListener("submit", function(e) {
            // Check if it is a standard logout form running with Thymeleaf / Spring Security
            const isLogout = form.action.includes('logout') || 
                             form.outerHTML.includes('logout') || 
                             (e.submitter && e.submitter.textContent.includes('Đăng xuất'));
            
            // Allow the default Thymeleaf / Spring Security submission for real logouts
            if (isLogout && !form.getAttribute('action').startsWith('#')) {
                return;
            }

            e.preventDefault();
            
            // For demo logout redirect fallback
            if (isLogout) {
                window.location.href = "login.html?logout";
                return;
            }
            
            if (form.checkValidity && !form.checkValidity()) {
                form.classList.add("was-validated");
                return;
            }
            
            // Show Success Simulation Toast
            showSimulationToast();
            
            // Redirect simulation back to matching list page after 1 second
            setTimeout(simulateRedirect, 1000);
        });
    });

    /**
     * Show custom Bootstrap toast for static demo feedback
     */
    function showSimulationToast() {
        const toastContainer = document.createElement("div");
        toastContainer.className = "position-fixed top-0 end-0 p-3 toast-container-custom";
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
        setTimeout(() => { 
            toastContainer.remove(); 
        }, 3000);
    }

    /**
     * Redirect to mock list page based on current URL parameters / names
     */
    function simulateRedirect() {
        const currentUrl = window.location.href;
        if (currentUrl.includes("user-form")) {
            window.location.href = "admin-users.html";
        } else if (currentUrl.includes("product-form")) {
            window.location.href = "manager-products.html";
        } else if (currentUrl.includes("sku-form")) {
            window.location.href = "manager-skus.html";
        } else if (currentUrl.includes("supplier-form")) {
            window.location.href = "manager-suppliers.html";
        } else if (currentUrl.includes("partner-form")) {
            window.location.href = "manager-partners.html";
        } else if (currentUrl.includes("change-password")) {
            window.location.href = "manager-dashboard.html";
        } else if (currentUrl.includes("po-create")) {
            window.location.href = "coordinator-po-list.html";
        } else if (currentUrl.includes("so-create")) {
            window.location.href = "coordinator-so-list.html";
        } else if (currentUrl.includes("check-create")) {
            window.location.href = "manager-check-list.html";
        } else if (currentUrl.includes("so-picking")) {
            window.location.href = "staff-so-picking.html";
        } else if (currentUrl.includes("so-exception")) {
            window.location.href = "manager-so-exception.html";
        }
    }
});
