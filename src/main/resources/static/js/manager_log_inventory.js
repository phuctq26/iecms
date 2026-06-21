/**
 * INVENTORY LOG — FRONTEND BEHAVIOR SYSTEM
 * Handles quick date presets, multi-field filtering, detail row toggles, 
 * reference modal bindings, and interactive KPI filters.
 */

document.addEventListener("DOMContentLoaded", function () {
    // Select filter elements
    const startDateInput = document.getElementById("startDate");
    const endDateInput = document.getElementById("endDate");
    const skuCodeInput = document.getElementById("skuCode");
    const logTypeSelect = document.getElementById("logType");
    const actorSelect = document.getElementById("actorFilter");
    const refCodeInput = document.getElementById("refCode");
    const anomalyCheck = document.getElementById("anomalyOnly");

    // Table elements
    const logTableBody = document.getElementById("logTableBody");
    const logRows = document.querySelectorAll(".log-row");
    const shownCountEl = document.getElementById("shownCount");
    const totalCountEl = document.getElementById("totalCount");

    // Preset buttons
    const presetBtns = document.querySelectorAll(".preset-btn");

    // KPI cards
    const kpiReceipt = document.getElementById("kpiReceipt");
    const kpiIssue = document.getElementById("kpiIssue");
    const kpiAdjust = document.getElementById("kpiAdjust");
    const kpiAnomaly = document.getElementById("kpiAnomalyCard");

    // Anomaly Toggle button in Results bar
    const anomalyFilterToggleBtn = document.getElementById("anomalyFilterToggleBtn");

    // Mock Document database for modal display
    const docDatabase = {
        "PO-2026-0038": {
            type: "Đơn Nhập Kho (PO)",
            badgeClass: "bg-success bg-opacity-10 text-success",
            icon: "bi-file-earmark-arrow-down",
            field1Label: "Nhà cung cấp",
            field1Val: "Công ty Cổ phần Dệt may Phong Phú",
            field2Label: "Ngày nhận hàng",
            field2Val: "22/05/2026 16:30",
            field3Label: "Người kiểm hàng",
            field3Val: "staff",
            field4Label: "Trạng thái",
            field4Val: "Đã hoàn thành nhập kho (COMPLETED)",
            notes: "Nhập kho hoàn tất cho lô hàng Áo Thun Basic Nam. Hàng nguyên đai nguyên kiện, không lỗi hỏng, xếp kệ A1-02."
        },
        "PO-2026-0039": {
            type: "Đơn Nhập Kho (PO)",
            badgeClass: "bg-success bg-opacity-10 text-success",
            icon: "bi-file-earmark-arrow-down",
            field1Label: "Nhà cung cấp",
            field1Val: "Công ty Cổ phần Dệt may Phong Phú",
            field2Label: "Ngày nhận hàng",
            field2Val: "23/05/2026 09:00",
            field3Label: "Người kiểm hàng",
            field3Val: "staff",
            field4Label: "Trạng thái",
            field4Val: "Đã hoàn thành nhập kho (COMPLETED)",
            notes: "Lô hàng bổ sung 200 chiếc Áo Thun Basic Nam (Đen, L). Đã kiểm đếm khớp số lượng chứng từ."
        },
        "SO-2026-0092": {
            type: "Đơn Xuất Kho (SO)",
            badgeClass: "bg-warning bg-opacity-10 text-warning",
            icon: "bi-file-earmark-arrow-up",
            field1Label: "Khách hàng / Đối tác",
            field1Val: "Đại lý Thời trang Nam Hà Nội (Nguyễn Văn A)",
            field2Label: "Ngày xuất kho",
            field2Val: "24/05/2026 14:00",
            field3Label: "Người xuất hàng",
            field3Val: "staff",
            field4Label: "Trạng thái",
            field4Val: "Đã giao hàng (SHIPPED)",
            notes: "Xuất kho giao cho đơn vị vận chuyển Viettel Post. Hàng bọc túi nilon chống ẩm đóng thùng carton."
        },
        "ADJ-2026-0012": {
            type: "Yêu cầu Điều Chỉnh (ADJUST)",
            badgeClass: "bg-indigo bg-opacity-10 text-indigo",
            icon: "bi-sliders",
            field1Label: "Mã đợt kiểm kê gốc",
            field1Val: "IC-2026-05 (Đợt kiểm kê định kỳ tháng 5)",
            field2Label: "Ngày đối chiếu",
            field2Val: "25/05/2026 11:00",
            field3Label: "Người phê duyệt",
            field3Val: "manager",
            field4Label: "Loại điều chỉnh",
            field4Val: "Hao hụt thất thoát (BẤT THƯỜNG)",
            notes: "CẢNH BÁO: Số lượng thực tế thiếu hụt 10 cái so với số sách. Nghi ngờ bị thất lạc trong quá trình xuất hàng lẻ hoặc hao hụt chưa rõ nguyên nhân. Đã báo cáo ban giám đốc."
        },
        "ADJ-2026-0013": {
            type: "Yêu cầu Điều Chỉnh (ADJUST)",
            badgeClass: "bg-indigo bg-opacity-10 text-indigo",
            icon: "bi-sliders",
            field1Label: "Mã đợt kiểm kê gốc",
            field1Val: "IC-2026-05 (Đợt kiểm kê định kỳ tháng 5)",
            field2Label: "Ngày đối chiếu",
            field2Val: "26/05/2026 08:30",
            field3Label: "Người phê duyệt",
            field3Val: "manager",
            field4Label: "Loại điều chỉnh",
            field4Val: "Thừa do lạc kệ kho",
            notes: "Tìm thấy 3 chiếc Áo thun lạc tại kệ Zone B3 (đúng vị trí phải là A2). Điều chỉnh tăng để khớp số lượng thực tế tại A2-03."
        }
    };

    // Global utility to format date into yyyy-mm-dd
    function formatDate(date) {
        const yyyy = date.getFullYear();
        const mm = String(date.getMonth() + 1).padStart(2, '0');
        const dd = String(date.getDate()).padStart(2, '0');
        return `${yyyy}-${mm}-${dd}`;
    }

    // Helper to parse "dd/MM/yyyy HH:mm:ss" or "dd/MM/yyyy" into Javascript Date
    function parseRowDate(dateStr) {
        if (!dateStr) return new Date();
        const datePart = dateStr.split(" ")[0];
        const parts = datePart.split("/");
        const day = parseInt(parts[0], 10);
        const month = parseInt(parts[1], 10) - 1;
        const year = parseInt(parts[2], 10);
        return new Date(year, month, day);
    }

    // Dynamic Filter Engine
    window.applyFilters = function() {
        const startVal = startDateInput.value;
        const endVal = endDateInput.value;
        const skuQuery = skuCodeInput.value.toLowerCase().trim();
        const typeFilter = logTypeSelect.value;
        const actorFilter = actorSelect.value;
        const refQuery = refCodeInput.value.toLowerCase().trim();
        const anomalyChecked = anomalyCheck.checked;

        let visibleCount = 0;

        // Date boundaries
        let startDate = null;
        let endDate = null;
        if (startVal) {
            startDate = new Date(startVal);
            startDate.setHours(0, 0, 0, 0);
        }
        if (endVal) {
            endDate = new Date(endVal);
            endDate.setHours(23, 59, 59, 999);
        }

        logRows.forEach(row => {
            let isMatch = true;
            const id = row.getAttribute("data-id");
            const detailRow = document.getElementById(`detail-${id}`);

            // 1. Filter by Date range
            const rowDate = parseRowDate(row.getAttribute("data-time"));
            if (startDate && rowDate < startDate) isMatch = false;
            if (endDate && rowDate > endDate) isMatch = false;

            // 2. Filter by SKU / Product Name
            if (isMatch && skuQuery) {
                const sku = (row.getAttribute("data-sku") || "").toLowerCase();
                const product = (row.getAttribute("data-product") || "").toLowerCase();
                if (!sku.includes(skuQuery) && !product.includes(skuQuery)) {
                    isMatch = false;
                }
            }

            // 3. Filter by Transaction Type
            if (isMatch && typeFilter) {
                const type = row.getAttribute("data-type");
                if (type !== typeFilter) isMatch = false;
            }

            // 4. Filter by Actor
            if (isMatch && actorFilter) {
                const actor = row.getAttribute("data-actor");
                if (actor !== actorFilter) isMatch = false;
            }

            // 5. Filter by Reference Code
            if (isMatch && refQuery) {
                const ref = (row.getAttribute("data-ref") || "").toLowerCase();
                if (!ref.includes(refQuery)) {
                    isMatch = false;
                }
            }

            // 6. Filter by Anomaly
            if (isMatch && anomalyChecked) {
                const isAnomaly = row.getAttribute("data-anomaly") === "true";
                if (!isAnomaly) isMatch = false;
            }

            // Show or hide row
            if (isMatch) {
                row.style.display = "";
                visibleCount++;
            } else {
                row.style.display = "none";
                // If main row is hidden, detail row must be hidden and collapsed
                if (detailRow) {
                    detailRow.classList.remove("show");
                    const expandBtn = document.getElementById(`btn-${id}`);
                    if (expandBtn) expandBtn.classList.remove("open");
                }
            }
        });

        // Update counts
        shownCountEl.textContent = visibleCount;
        totalCountEl.textContent = logRows.length;

        const shownSummaryCountEl = document.getElementById("shownSummaryCount");
        if (shownSummaryCountEl) shownSummaryCountEl.textContent = visibleCount;
        const totalSummaryCountEl = document.getElementById("totalSummaryCount");
        if (totalSummaryCountEl) totalSummaryCountEl.textContent = logRows.length;

        // Toggle Empty state row
        let emptyRow = document.getElementById("emptyStateRow");
        if (visibleCount === 0) {
            if (!emptyRow) {
                emptyRow = document.createElement("tr");
                emptyRow.id = "emptyStateRow";
                emptyRow.innerHTML = `
                    <td colspan="9">
                        <div class="empty-state">
                            <i class="bi bi-inbox text-muted"></i>
                            <p class="mb-0 fw-500">Không tìm thấy nhật ký biến động tồn kho phù hợp.</p>
                            <small class="text-muted">Thử thay đổi bộ lọc hoặc xóa điều kiện tìm kiếm.</small>
                        </div>
                    </td>
                `;
                logTableBody.appendChild(emptyRow);
            } else {
                emptyRow.style.display = "";
            }
        } else if (emptyRow) {
            emptyRow.style.display = "none";
        }

        // Keep Results Bar anomaly button and KPI anomaly active state in sync
        if (anomalyChecked) {
            anomalyFilterToggleBtn.classList.add("active");
            kpiAnomaly.classList.add("anomaly-active-filter");
        } else {
            anomalyFilterToggleBtn.classList.remove("active");
            kpiAnomaly.classList.remove("anomaly-active-filter");
        }
    };

    // Clear all filters
    window.clearFilters = function() {
        startDateInput.value = "2026-05-01";
        endDateInput.value = "2026-05-31";
        skuCodeInput.value = "";
        logTypeSelect.value = "";
        actorSelect.value = "";
        refCodeInput.value = "";
        anomalyCheck.checked = false;

        // Reset quick preset active state to 'This Month'
        presetBtns.forEach(btn => {
            if (btn.getAttribute("data-preset") === "thismonth") {
                btn.classList.add("active");
            } else {
                btn.classList.remove("active");
            }
        });

        // Reset KPI cards active state classes
        kpiReceipt.style.boxShadow = "";
        kpiIssue.style.boxShadow = "";
        kpiAdjust.style.boxShadow = "";

        applyFilters();
    };

    // Toggle row details
    window.toggleDetail = function(id) {
        const detailRow = document.getElementById(`detail-${id}`);
        const expandBtn = document.getElementById(`btn-${id}`);
        
        if (detailRow) {
            const isCurrentlyShown = detailRow.classList.contains("show");
            
            // Toggle detail row class
            if (isCurrentlyShown) {
                detailRow.classList.remove("show");
                if (expandBtn) expandBtn.classList.remove("open");
            } else {
                detailRow.classList.add("show");
                if (expandBtn) expandBtn.classList.add("open");
            }
        }
    };

    // Show Reference document details inside modal
    window.showRefModal = function(code, typeCode) {
        const modalEl = document.getElementById("refDocModal");
        if (!modalEl) return;

        const doc = docDatabase[code] || {
            type: typeCode === "PO" ? "Đơn Nhập Kho (PO)" : typeCode === "SO" ? "Đơn Xuất Kho (SO)" : "Chứng từ Điều Chỉnh (ADJUST)",
            badgeClass: typeCode === "PO" ? "bg-success bg-opacity-10 text-success" : typeCode === "SO" ? "bg-warning bg-opacity-10 text-warning" : "bg-indigo bg-opacity-10 text-indigo",
            icon: typeCode === "PO" ? "bi-file-earmark-arrow-down" : typeCode === "SO" ? "bi-file-earmark-arrow-up" : "bi-sliders",
            field1Label: "Đối tác liên quan",
            field1Val: "Đang cập nhật...",
            field2Label: "Ngày thực hiện",
            field2Val: "Đang cập nhật...",
            field3Label: "Người xử lý",
            field3Val: "Đang cập nhật...",
            field4Label: "Tình trạng",
            field4Val: "Đang xử lý",
            notes: "Thông tin chứng từ đang được đồng bộ hóa từ hệ thống."
        };

        // Populate Modal Fields
        document.getElementById("modalRefCode").textContent = code;
        
        const badge = document.getElementById("modalRefBadge");
        badge.className = `ref-modal-badge ${doc.badgeClass}`;
        badge.innerHTML = `<i class="bi ${doc.icon} me-1"></i> ${doc.type}`;

        document.getElementById("modalFieldLabel1").textContent = doc.field1Label;
        document.getElementById("modalFieldValue1").textContent = doc.field1Val;

        document.getElementById("modalFieldLabel2").textContent = doc.field2Label;
        document.getElementById("modalFieldValue2").textContent = doc.field2Val;

        document.getElementById("modalFieldLabel3").textContent = doc.field3Label;
        document.getElementById("modalFieldValue3").textContent = doc.field3Val;

        document.getElementById("modalFieldLabel4").textContent = doc.field4Label;
        document.getElementById("modalFieldValue4").textContent = doc.field4Val;

        document.getElementById("modalRefNotes").textContent = doc.notes;

        // Show Modal using Bootstrap library
        const modal = new bootstrap.Modal(modalEl);
        modal.show();
    };

    // Toggle Anomaly filters from Results bar button
    window.toggleAnomalyFilter = function() {
        anomalyCheck.checked = !anomalyCheck.checked;
        applyFilters();
    };

    // Toggle Anomaly from KPI card click
    window.toggleAnomalyFromKPI = function() {
        anomalyCheck.checked = !anomalyCheck.checked;
        applyFilters();
    };

    // Setup Date Presets listener
    presetBtns.forEach(btn => {
        btn.addEventListener("click", function () {
            presetBtns.forEach(b => b.classList.remove("active"));
            this.classList.add("active");

            const preset = this.getAttribute("data-preset");
            const today = new Date();

            let start = new Date();
            let end = new Date();

            switch (preset) {
                case "today":
                    start = today;
                    end = today;
                    break;
                case "yesterday":
                    const yesterday = new Date();
                    yesterday.setDate(today.getDate() - 1);
                    start = yesterday;
                    end = yesterday;
                    break;
                case "thisweek":
                    // Monday is start of week
                    const dayOfWeek = today.getDay(); // 0 is Sunday, 1 is Monday
                    const diffToMonday = today.getDate() - dayOfWeek + (dayOfWeek === 0 ? -6 : 1);
                    const monday = new Date(today.setDate(diffToMonday));
                    start = monday;
                    end = new Date();
                    break;
                case "thismonth":
                    start = new Date(today.getFullYear(), today.getMonth(), 1);
                    end = new Date(today.getFullYear(), today.getMonth() + 1, 0);
                    break;
                case "lastmonth":
                    start = new Date(today.getFullYear(), today.getMonth() - 1, 1);
                    end = new Date(today.getFullYear(), today.getMonth(), 0);
                    break;
                case "custom":
                    // Do nothing, let user select
                    return;
            }

            startDateInput.value = formatDate(start);
            endDateInput.value = formatDate(end);
            applyFilters();
        });
    });

    // KPI Card Click filters for RECEIPT, ISSUE, ADJUST
    kpiReceipt.addEventListener("click", function() {
        resetKpiBorder();
        if (logTypeSelect.value === "RECEIPT") {
            logTypeSelect.value = "";
        } else {
            logTypeSelect.value = "RECEIPT";
            this.style.boxShadow = "0 0 0 2px #22c55e";
        }
        anomalyCheck.checked = false;
        applyFilters();
    });

    kpiIssue.addEventListener("click", function() {
        resetKpiBorder();
        if (logTypeSelect.value === "ISSUE") {
            logTypeSelect.value = "";
        } else {
            logTypeSelect.value = "ISSUE";
            this.style.boxShadow = "0 0 0 2px #f59e0b";
        }
        anomalyCheck.checked = false;
        applyFilters();
    });

    kpiAdjust.addEventListener("click", function() {
        resetKpiBorder();
        if (logTypeSelect.value === "ADJUST") {
            logTypeSelect.value = "";
        } else {
            logTypeSelect.value = "ADJUST";
            this.style.boxShadow = "0 0 0 2px #6366f1";
        }
        anomalyCheck.checked = false;
        applyFilters();
    });

    function resetKpiBorder() {
        kpiReceipt.style.boxShadow = "";
        kpiIssue.style.boxShadow = "";
        kpiAdjust.style.boxShadow = "";
    }

    // Initialize display values on load
    applyFilters();
});
