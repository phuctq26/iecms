// Định nghĩa closeToast ở global scope để các nút HTML onclick="closeToast(...)" gọi được
function closeToast(toastId) {
    const toast = document.getElementById(toastId);
    if (toast) {
        toast.style.transition = "opacity 0.3s ease, transform 0.3s ease";
        toast.style.opacity = "0";
        toast.style.transform = "translateY(-20px)";
        setTimeout(() => {
            if (toast.parentNode) {
                toast.remove();
            }
        }, 300);
    }
}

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

    // ── 2. Tự động ẩn toast sau 4 giây ──
    const toasts = document.querySelectorAll(".toast-custom");
    toasts.forEach(function (toast) {
        setTimeout(function () {
            closeToast(toast.id);
        }, 4000);
    });

    // ── 3. Attach input state listeners ──
    const actualInputs = document.querySelectorAll(".actual-qty-input");
    actualInputs.forEach(input => {
        input.addEventListener("input", updateSubmitButtonState);
    });
    updateSubmitButtonState();
});

// Helper: Show custom toast message (aligned with manager toast styling)
function showAlert(message, type = "success") {
    // Generate a unique ID for the toast
    const toastId = "toast-" + Date.now();

    // Determine icon and title based on type
    let iconClass = "fa-solid fa-circle-check";
    let title = "Thành công";
    let toastClass = "toast-success";

    if (type === "danger" || type === "error") {
        iconClass = "fa-solid fa-circle-exclamation";
        title = "Thất bại";
        toastClass = "toast-error";
    } else if (type === "warning") {
        iconClass = "fa-solid fa-triangle-exclamation";
        title = "Cảnh báo";
        toastClass = "toast-error";
    } else if (type === "info") {
        iconClass = "fa-solid fa-circle-info";
        title = "Thông báo";
        toastClass = "toast-success";
    }

    // Create toast container
    const toast = document.createElement("div");
    toast.id = toastId;
    toast.className = `toast-custom ${toastClass}`;

    // HTML structure exactly matching manager toasts
    toast.innerHTML = `
        <div class="toast-body">
            <div class="toast-content-wrapper">
                <i class="${iconClass} toast-icon"></i>
                <div class="toast-text">
                    <h6 class="toast-title">${title}</h6>
                    <p class="toast-message">${message}</p>
                </div>
            </div>
            <div class="toast-action-bar">
                <button type="button" class="btn-success-toast-close" onclick="closeToast('${toastId}')">Đóng</button>
            </div>
        </div>
    `;

    // Append to body
    document.body.appendChild(toast);

    // Auto dismiss after 4 seconds
    setTimeout(() => {
        closeToast(toastId);
    }, 4000);
}

// ── Bulk Save Draft ──
function saveDraft(code) {
    const rows = document.querySelectorAll("#skuTable tbody tr");
    const counts = [];

    for (const row of rows) {
        const itemId = parseInt(row.id.replace("row-", ""));
        const actualQtyInput = row.querySelector(".actual-qty-input");
        const defectiveQtyInput = row.querySelector(".defective-qty-input");
        const reasonInput = row.querySelector(".reason-input");

        const actualQtyVal = actualQtyInput.value.trim() !== "" ? parseInt(actualQtyInput.value) : null;
        const defectiveQtyVal = defectiveQtyInput.value.trim() !== "" ? parseInt(defectiveQtyInput.value) : 0;
        const reasonVal = reasonInput.value.trim();

        if (actualQtyVal !== null && (isNaN(actualQtyVal) || actualQtyVal < 0)) {
            showAlert("Số lượng thực đếm không hợp lệ.", "warning");
            actualQtyInput.focus();
            return;
        }
        if (isNaN(defectiveQtyVal) || defectiveQtyVal < 0) {
            showAlert("Số lượng hàng lỗi không hợp lệ.", "warning");
            defectiveQtyInput.focus();
            return;
        }

        counts.push({
            itemId: itemId,
            actualQty: actualQtyVal,
            defectiveQty: defectiveQtyVal,
            reason: reasonVal
        });
    }

    const csrfToken = document.querySelector('input[name="_csrf"]')?.value;

    fetch("/staff/inventorycheck/api/save-draft", {
        method: "POST",
        headers: {
            "Content-Type": "application/json",
            "X-CSRF-TOKEN": csrfToken
        },
        body: JSON.stringify({
            code: code,
            counts: counts
        })
    })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                showAlert("Lưu nháp số liệu kiểm kê thành công!", "success");
                updateSubmitButtonState();
            } else {
                showAlert("Không thể lưu nháp: " + data.message, "danger");
            }
        })
        .catch(error => {
            console.error("Error:", error);
            showAlert("Lỗi kết nối hệ thống.", "danger");
        });
}

// ── Submit Report Verification ──
function submitReportCheck() {
    const rows = document.querySelectorAll("#skuTable tbody tr");
    for (const row of rows) {
        const actualQtyInput = row.querySelector(".actual-qty-input");
        if (actualQtyInput.value.trim() === "") {
            showAlert("Vui lòng điền đầy đủ số lượng thực đếm cho tất cả SKU trước khi gửi báo cáo.", "warning");
            actualQtyInput.focus();
            return;
        }
    }
    if (confirm("Bạn có chắc chắn muốn gửi báo cáo đợt kiểm kê này lên Quản lý duyệt?")) {
        const saveDraftBtn = document.getElementById("saveDraftBtn");
        const code = saveDraftBtn.getAttribute("data-code");
        const counts = [];

        for (const row of rows) {
            const itemId = parseInt(row.id.replace("row-", ""));
            const actualQtyInput = row.querySelector(".actual-qty-input");
            const defectiveQtyInput = row.querySelector(".defective-qty-input");
            const reasonInput = row.querySelector(".reason-input");

            const actualQtyVal = actualQtyInput.value.trim() !== "" ? parseInt(actualQtyInput.value) : null;
            const defectiveQtyVal = defectiveQtyInput.value.trim() !== "" ? parseInt(defectiveQtyInput.value) : 0;
            const reasonVal = reasonInput.value.trim();

            counts.push({
                itemId: itemId,
                actualQty: actualQtyVal,
                defectiveQty: defectiveQtyVal,
                reason: reasonVal
            });
        }

        const csrfToken = document.querySelector('input[name="_csrf"]')?.value;
        showAlert("Đang lưu số liệu và gửi báo cáo...", "info");

        fetch("/staff/inventorycheck/api/save-draft", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "X-CSRF-TOKEN": csrfToken
            },
            body: JSON.stringify({
                code: code,
                counts: counts
            })
        })
            .then(response => response.json())
            .then(data => {
                if (data.success) {
                    document.getElementById("submitReportForm").submit();
                } else {
                    showAlert("Không thể tự động lưu số liệu trước khi gửi: " + data.message, "danger");
                }
            })
            .catch(error => {
                console.error("Error:", error);
                showAlert("Lỗi kết nối hệ thống.", "danger");
            });
    }
}

// ── Update Submit Button Enabling State ──
function updateSubmitButtonState() {
    const rows = document.querySelectorAll("#skuTable tbody tr");
    let allFilled = true;
    for (const row of rows) {
        const actualQtyInput = row.querySelector(".actual-qty-input");
        if (!actualQtyInput || actualQtyInput.value.trim() === "") {
            allFilled = false;
            break;
        }
    }

    const submitBtn = document.getElementById("submitReportBtn");
    if (submitBtn) {
        if (allFilled && rows.length > 0) {
            submitBtn.removeAttribute("disabled");
            submitBtn.classList.remove("btn-secondary", "disabled");
            submitBtn.classList.add("btn-primary");
        } else {
            submitBtn.setAttribute("disabled", "true");
            submitBtn.classList.remove("btn-primary");
            submitBtn.classList.add("btn-secondary", "disabled");
        }
    }
}

// ── Claim Inventory Check ──
function claimCheck(code) {
    if (confirm("Bạn có chắc chắn muốn nhận thực hiện đợt kiểm kê này?")) {
        const csrfToken = document.querySelector('input[name="_csrf"]')?.value;
        showAlert("Đang nhận đơn kiểm kê...", "info");
        
        fetch("/staff/inventorycheck/api/claim-check", {
            method: "POST",
            headers: {
                "Content-Type": "application/json",
                "X-CSRF-TOKEN": csrfToken
            },
            body: JSON.stringify({
                code: code
            })
        })
        .then(response => response.json())
        .then(data => {
            if (data.success) {
                showAlert("Nhận đơn kiểm kê thành công!", "success");
                setTimeout(() => {
                    window.location.reload();
                }, 1000);
            } else {
                showAlert("Không thể nhận đơn: " + data.message, "danger");
            }
        })
        .catch(error => {
            console.error("Error:", error);
            showAlert("Lỗi kết nối hệ thống.", "danger");
        });
    }
}
