document.addEventListener("DOMContentLoaded", function () {

    // ────────────────────────────────────────────────────────
    // 1. Modal Toggle trạng thái hoạt động SKU
    // ────────────────────────────────────────────────────────
    const modalEl = document.getElementById("skuStatusModal");
    if (modalEl) {
        const skuStatusModal = new bootstrap.Modal(modalEl);
        const toggleButtons = document.querySelectorAll(".btn-toggle-sku-status");

        toggleButtons.forEach(function (btn) {
            btn.addEventListener("click", function () {
                const skuId = this.getAttribute("data-id");
                const skuCode = this.getAttribute("data-code");
                const isActive = this.getAttribute("data-active") === "true";

                // Cập nhật hidden input skuId
                document.getElementById("statusSkuId").value = skuId;

                // Cập nhật action của form trỏ đúng endpoint
                document.getElementById("skuStatusForm").action =
                    "/manager/skus/" + skuId + "/toggle-status";

                // Nội dung mô tả
                const msgEl = document.getElementById("skuStatusModalText");
                msgEl.innerHTML = isActive
                    ? "Bạn đang chuẩn bị <strong>dừng hoạt động</strong> biến thể SKU <strong>" + skuCode + "</strong>. " +
                    "Biến thể sẽ không thể tạo đơn xuất (SO) mới."
                    : "Bạn đang chuẩn bị <strong>kích hoạt</strong> biến thể SKU <strong>" + skuCode + "</strong>. " +
                    "Biến thể sẽ khả dụng để thực hiện giao dịch.";

                // Tiêu đề modal
                document.getElementById("skuStatusModalTitle").innerText =
                    isActive ? "Khóa biến thể SKU" : "Kích hoạt biến thể SKU";

                // Icon + màu nút xác nhận
                const iconEl = document.getElementById("skuStatusModalIcon");
                const iconBgEl = document.getElementById("skuStatusModalIconBg");
                const confirmEl = document.getElementById("skuStatusConfirmBtn");

                if (isActive) {
                    iconEl.className = "bi bi-toggle-off text-danger";
                    iconBgEl.style.backgroundColor = "var(--danger-light, #FEE2E2)";
                    confirmEl.className = "btn btn-danger";
                } else {
                    iconEl.className = "bi bi-toggle-on text-success";
                    iconBgEl.style.backgroundColor = "var(--success-light, #DCFCE7)";
                    confirmEl.className = "btn btn-success";
                }

                skuStatusModal.show();
            });
        });
    }

    // ────────────────────────────────────────────────────────
    // 2. Tom Select cho các bộ lọc
    // ────────────────────────────────────────────────────────
    if (typeof TomSelect !== 'undefined') {
        document.querySelectorAll('.tom-select-filter').forEach(function(el) {
            new TomSelect(el, {
                create: false,
                allowEmptyOption: true,
                plugins: ['clear_button'],
                classNames: {
                    control: 'form-select ts-control',
                }
            });
        });
    }
});