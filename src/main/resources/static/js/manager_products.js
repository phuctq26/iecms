// --- src/main/resources/static/js/manager_products.js ---
function closeToast(toastId) {
    const toast = document.getElementById(toastId);
    if (toast) {
        toast.style.transition = "opacity 0.3s ease, transform 0.3s ease";
        toast.style.opacity = "0";
        toast.style.transform = "translateX(100px)";
        setTimeout(() => { if (toast.parentNode) toast.parentNode.removeChild(toast); }, 300);
    }
}

document.addEventListener("DOMContentLoaded", function () {
    const toasts = document.querySelectorAll(".toast-custom");
    toasts.forEach(toast => {
        setTimeout(() => { if (document.getElementById(toast.id)) closeToast(toast.id); }, 8000);
    });

    const statusModalEl = document.getElementById('statusModal');
    if (statusModalEl) {
        const statusModal = new bootstrap.Modal(statusModalEl);
        const toggleButtons = document.querySelectorAll('.btn-toggle-status');

        toggleButtons.forEach(btn => {
            btn.addEventListener('click', function () {
                const prodId = this.getAttribute('data-id');
                const prodName = this.getAttribute('data-name');
                const isActive = this.getAttribute('data-active') === 'true';

                document.getElementById('statusProductId').value = prodId;
                document.getElementById('statusModalText').innerHTML = isActive
                    ? `Bạn đang chuẩn bị dừng kinh doanh sản phẩm <strong>${prodName}</strong>. Tất cả các biến thể SKU thuộc sản phẩm này cũng sẽ tạm dừng giao dịch mới.`
                    : `Bạn đang chuẩn bị mở lại kinh doanh sản phẩm <strong>${prodName}</strong>. Người dùng sẽ có thể đặt hàng và xuất kho các biến thể liên quan.`;

                document.getElementById('statusModalTitle').innerText = isActive ? "Ngừng kinh doanh" : "Kích hoạt kinh doanh";
                const iconEl = document.getElementById('statusModalIcon');
                const iconBg = document.getElementById('statusModalIconBg');
                const confirmBtn = document.getElementById('statusConfirmBtn');

                if (isActive) {
                    iconEl.className = "bi bi-toggle-off text-danger";
                    iconBg.style.backgroundColor = "var(--danger-light)";
                    confirmBtn.className = "btn btn-danger";
                } else {
                    iconEl.className = "bi bi-toggle-on text-success";
                    iconBg.style.backgroundColor = "var(--success-light)";
                    confirmBtn.className = "btn btn-success";
                }
                statusModal.show();
            });
        });
    }


    // Season multi-select dropdown text update
    const seasonCheckboxes = document.querySelectorAll(".season-checkbox");
    const seasonDropdownText = document.getElementById("seasonDropdownText");

    if (seasonDropdownText && seasonCheckboxes.length > 0) {
        function updateSeasonDropdownText() {
            const checkedLabels = [];
            seasonCheckboxes.forEach(cb => {
                if (cb.checked) {
                    const label = cb.closest(".form-check").querySelector(".form-check-label");
                    if (label) {
                        checkedLabels.push(label.textContent.trim());
                    }
                }
            });

            if (checkedLabels.length > 0) {
                seasonDropdownText.textContent = checkedLabels.join(", ");
                seasonDropdownText.style.fontWeight = "600";
            } else {
                seasonDropdownText.textContent = "Chọn mùa vụ...";
                seasonDropdownText.style.fontWeight = "normal";
            }
        }

        seasonCheckboxes.forEach(cb => {
            cb.addEventListener("change", updateSeasonDropdownText);
        });

        // Run once on load to show initial selections
        updateSeasonDropdownText();
    }
});
