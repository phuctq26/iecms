/* ==========================================================================
   IECMS WMS — Staff Inventory Counting Javascript Logic
   ========================================================================== */

document.addEventListener("DOMContentLoaded", function () {
    // ── 1. SKU Search Filter ──
    const searchInput = document.getElementById("skuSearchInput");
    if (searchInput) {
        searchInput.addEventListener("input", function () {
            const filterVal = this.value.toLowerCase().trim();
            const rows = document.querySelectorAll("#skuTable tbody tr");
            
            rows.forEach(function (row) {
                const productName = row.querySelector(".productName").textContent.toLowerCase();
                const skuCode = row.querySelector(".skuCode").textContent.toLowerCase();
                
                if (productName.includes(filterVal) || skuCode.includes(filterVal)) {
                    row.classList.remove("d-none");
                } else {
                    row.classList.add("d-none");
                }
            });
        });
    }
});

// Helper: Show alert message
function showAlert(message, type = "success") {
    const alertBox = document.getElementById("alertMessage");
    const alertText = document.getElementById("alertText");
    if (alertBox && alertText) {
        alertBox.className = `alert alert-dismissible fade show shadow-sm mb-4 alert-${type}`;
        alertText.textContent = message;
        alertBox.classList.remove("d-none");
        
        // Auto scroll to top of content
        window.scrollTo({ top: 0, behavior: "smooth" });
        
        // Auto dismiss after 5s
        setTimeout(() => {
            alertBox.classList.add("d-none");
        }, 5000);
    }
}

// ── 2. Claim Task (Nhận đếm) ──
function claimSku(itemId) {
    const row = document.getElementById(`row-${itemId}`);
    if (!row) return;

    const csrfToken = document.querySelector('input[name="_csrf"]')?.value;
    const formData = new FormData();
    formData.append("itemId", itemId);
    if (csrfToken) formData.append("_csrf", csrfToken);

    fetch("/staff/inventorycheck/api/claim", {
        method: "POST",
        body: formData
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            showAlert("Nhận đếm SKU thành công! Hãy nhập số liệu.", "success");
            
            // 1. Cập nhật Badge Trạng thái thành Đang đếm
            const statusCol = row.querySelector(".status-col");
            statusCol.innerHTML = `<span class="badge status-badge bg-primary bg-opacity-15 text-primary">Đang đếm</span>`;
            
            // 2. Cập nhật Người đếm
            const countedByCol = row.querySelector(".counted-by-col");
            countedByCol.innerHTML = `<span class="counted-by-name text-secondary fw-500">${data.countedBy}</span>`;
            
            // 3. Ẩn nút "Nhận đếm"
            const claimBtn = row.querySelector(".btn-action-claim");
            if (claimBtn) claimBtn.classList.add("d-none");
            
            // 4. Hiển thị các trường nhập dữ liệu và nút Lưu / Hủy
            row.querySelector(".placeholder-qty").classList.add("d-none");
            row.querySelector(".actual-qty-input").classList.remove("d-none");
            row.querySelector(".actual-qty-input").focus();

            row.querySelector(".placeholder-defective").classList.add("d-none");
            row.querySelector(".defective-qty-input").classList.remove("d-none");

            row.querySelector(".placeholder-reason").classList.add("d-none");
            row.querySelector(".reason-input").classList.remove("d-none");
            
            row.querySelector(".action-buttons-editing").classList.remove("d-none");
        } else {
            showAlert("Không thể nhận đếm: " + data.message, "danger");
        }
    })
    .catch(error => {
        console.error("Error:", error);
        showAlert("Lỗi kết nối hệ thống.", "danger");
    });
}

// ── 3. Cancel Claim (Hủy nhận) ──
function cancelClaimSku(itemId) {
    const row = document.getElementById(`row-${itemId}`);
    if (!row) return;

    const csrfToken = document.querySelector('input[name="_csrf"]')?.value;
    const formData = new FormData();
    formData.append("itemId", itemId);
    if (csrfToken) formData.append("_csrf", csrfToken);

    fetch("/staff/inventorycheck/api/cancel", {
        method: "POST",
        body: formData
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            showAlert("Hủy nhận đếm thành công.", "info");
            
            // 1. Reset Badge Trạng thái thành Chờ kiểm
            const statusCol = row.querySelector(".status-col");
            statusCol.innerHTML = `<span class="badge status-badge bg-warning bg-opacity-15 text-warning-dark">Chờ kiểm</span>`;
            
            // 2. Reset Người đếm
            const countedByCol = row.querySelector(".counted-by-col");
            countedByCol.innerHTML = `<span class="counted-by-name text-muted fst-italic">—</span>`;
            
            // 3. Ẩn input, hiện placeholder
            row.querySelector(".actual-qty-input").classList.add("d-none");
            row.querySelector(".placeholder-qty").classList.remove("d-none");

            row.querySelector(".defective-qty-input").classList.add("d-none");
            row.querySelector(".placeholder-defective").classList.remove("d-none");

            row.querySelector(".reason-input").classList.add("d-none");
            row.querySelector(".placeholder-reason").classList.remove("d-none");
            
            // 4. Reset các giá trị input
            row.querySelector(".actual-qty-input").value = 0;
            row.querySelector(".defective-qty-input").value = 0;
            row.querySelector(".reason-input").value = "";
            
            // 5. Ẩn cụm nút Lưu/Hủy, hiện nút Nhận đếm
            row.querySelector(".action-buttons-editing").classList.add("d-none");
            const claimBtn = row.querySelector(".btn-action-claim");
            if (claimBtn) claimBtn.classList.remove("d-none");
        } else {
            showAlert("Không thể hủy nhận: " + data.message, "danger");
        }
    })
    .catch(error => {
        console.error("Error:", error);
        showAlert("Lỗi kết nối hệ thống.", "danger");
    });
}

// ── 4. Save Count Results (Lưu) ──
function saveSku(itemId) {
    const row = document.getElementById(`row-${itemId}`);
    if (!row) return;

    const actualQtyInput = row.querySelector(".actual-qty-input");
    const defectiveQtyInput = row.querySelector(".defective-qty-input");
    const reasonInput = row.querySelector(".reason-input");

    const actualQtyVal = parseInt(actualQtyInput.value);
    const defectiveQtyVal = parseInt(defectiveQtyInput.value);
    const reasonVal = reasonInput.value.trim();

    if (isNaN(actualQtyVal) || actualQtyVal < 0) {
        showAlert("Số lượng thực đếm không hợp lệ.", "warning");
        actualQtyInput.focus();
        return;
    }

    if (isNaN(defectiveQtyVal) || defectiveQtyVal < 0) {
        showAlert("Số lượng hàng lỗi không hợp lệ.", "warning");
        defectiveQtyInput.focus();
        return;
    }

    const csrfToken = document.querySelector('input[name="_csrf"]')?.value;
    const formData = new FormData();
    formData.append("itemId", itemId);
    formData.append("actualQty", actualQtyVal);
    formData.append("defectiveQty", defectiveQtyVal);
    formData.append("reason", reasonVal);
    if (csrfToken) formData.append("_csrf", csrfToken);

    fetch("/staff/inventorycheck/api/submit", {
        method: "POST",
        body: formData
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            showAlert("Nộp số liệu kiểm kê thành công!", "success");
            
            // 1. Thêm class background xanh lá
            row.classList.add("row-counted");
            
            // 2. Cập nhật Badge Trạng thái thành Đã đếm
            const statusCol = row.querySelector(".status-col");
            statusCol.innerHTML = `<span class="badge status-badge bg-success bg-opacity-15 text-success">Đã đếm</span>`;
            
            // 3. Khóa input, hiển thị số liệu tĩnh dạng text
            actualQtyInput.classList.add("d-none");
            const staticActual = row.querySelector(".static-actual-qty");
            staticActual.textContent = actualQtyVal;
            staticActual.classList.remove("d-none");

            defectiveQtyInput.classList.add("d-none");
            const staticDefective = row.querySelector(".static-defective-qty");
            staticDefective.textContent = defectiveQtyVal;
            staticDefective.classList.remove("d-none");

            reasonInput.classList.add("d-none");
            const staticReason = row.querySelector(".static-reason");
            staticReason.textContent = reasonVal !== "" ? reasonVal : "—";
            staticReason.classList.remove("d-none");
            
            // 4. Ẩn cụm nút Lưu/Hủy, hiện Checkmark hoàn thành và Nút sửa
            row.querySelector(".action-buttons-editing").classList.add("d-none");
            row.querySelector(".completed-checkmark-wrapper").classList.remove("d-none");
            
            // 5. Kiểm tra xem toàn bộ các dòng hàng đã kiểm đếm xong chưa
            checkAllSkusCounted();
        } else {
            showAlert("Lưu kết quả thất bại: " + data.message, "danger");
        }
    })
    .catch(error => {
        console.error("Error:", error);
        showAlert("Lỗi kết nối hệ thống.", "danger");
    });
}

// ── 5. Edit Counted Sku Count (Sửa) ──
function editCountedSku(itemId) {
    const row = document.getElementById(`row-${itemId}`);
    if (!row) return;

    const csrfToken = document.querySelector('input[name="_csrf"]')?.value;
    const formData = new FormData();
    formData.append("itemId", itemId);
    if (csrfToken) formData.append("_csrf", csrfToken);

    fetch("/staff/inventorycheck/api/claim", {
        method: "POST",
        body: formData
    })
    .then(response => response.json())
    .then(data => {
        if (data.success) {
            showAlert("Bạn có thể chỉnh sửa số liệu kiểm kê ngay.", "info");
            
            // 1. Xóa class row-counted
            row.classList.remove("row-counted");
            
            // 2. Đổi badge sang Đang đếm
            const statusCol = row.querySelector(".status-col");
            statusCol.innerHTML = `<span class="badge status-badge bg-primary bg-opacity-15 text-primary">Đang đếm</span>`;
            
            // 3. Ẩn text tĩnh, hiện input
            row.querySelector(".static-actual-qty").classList.add("d-none");
            row.querySelector(".actual-qty-input").classList.remove("d-none");
            row.querySelector(".actual-qty-input").focus();

            row.querySelector(".static-defective-qty").classList.add("d-none");
            row.querySelector(".defective-qty-input").classList.remove("d-none");

            row.querySelector(".static-reason").classList.add("d-none");
            row.querySelector(".reason-input").classList.remove("d-none");

            // 4. Ẩn checkmark wrapper, hiện cụm nút Lưu/Hủy
            row.querySelector(".completed-checkmark-wrapper").classList.add("d-none");
            row.querySelector(".action-buttons-editing").classList.remove("d-none");
        } else {
            showAlert("Không thể chỉnh sửa: " + data.message, "danger");
        }
    })
    .catch(error => {
        console.error("Error:", error);
        showAlert("Lỗi kết nối hệ thống.", "danger");
    });
}

// Check if all lines are completed to notify staff
function checkAllSkusCounted() {
    const allRows = document.querySelectorAll("#skuTable tbody tr");
    let allFinished = true;
    allRows.forEach(row => {
        if (!row.classList.contains("row-counted")) {
            allFinished = false;
        }
    });

    if (allFinished && allRows.length > 0) {
        showAlert("Bạn đã đếm xong toàn bộ SKU. Hãy nhấn nút 'Gửi báo cáo kiểm kê cho Quản lý' ở cuối bảng để hoàn thành!", "success");
    }
}
