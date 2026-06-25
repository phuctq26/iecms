/**
 * ORDER LOG — FRONTEND BEHAVIOR SYSTEM
 * manager_log_orders.js
 *
 * Handles: date presets, filter form submission, pagination,
 * and KPI card quick-filter toggles.
 */

document.addEventListener("DOMContentLoaded", function () {

    // ── Filter inputs ─────────────────────────────────────────────────────
    const startDateInput = document.getElementById("fStartDate");
    const endDateInput   = document.getElementById("fEndDate");
    const ticketInput    = document.getElementById("fTicket");
    const actionSelect   = document.getElementById("fAction");
    const actorSelect    = document.getElementById("fActor");

    // Page state hidden inputs
    const pageNumberInput = document.getElementById("pageNumber");
    const pageSizeInput   = document.getElementById("pageSizeVal");

    // Preset buttons
    const presetBtns = document.querySelectorAll(".preset-btn");

    // ── Date formatter (yyyy-mm-dd) ───────────────────────────────────────
    function formatDate(date) {
        const yyyy = date.getFullYear();
        const mm   = String(date.getMonth() + 1).padStart(2, "0");
        const dd   = String(date.getDate()).padStart(2, "0");
        return `${yyyy}-${mm}-${dd}`;
    }

    // ── Apply filters ─────────────────────────────────────────────────────
    window.applyFilters = function () {
        if (pageNumberInput) pageNumberInput.value = 1;
        document.getElementById("orderLogFilterForm").submit();
    };

    // ── Pagination ────────────────────────────────────────────────────────
    window.changePage = function (pageNum) {
        if (pageNumberInput) {
            pageNumberInput.value = pageNum;
            document.getElementById("orderLogFilterForm").submit();
        }
    };

    window.changePageSize = function (sizeVal) {
        if (pageSizeInput && pageNumberInput) {
            pageSizeInput.value   = sizeVal;
            pageNumberInput.value = 1;
            document.getElementById("orderLogFilterForm").submit();
        }
    };

    // ── Clear all filters ────────────────────────────────────────────────
    window.clearFilters = function () {
        const now      = new Date();
        const firstDay = new Date(now.getFullYear(), now.getMonth(), 1);
        const lastDay  = new Date(now.getFullYear(), now.getMonth() + 1, 0);

        if (startDateInput) startDateInput.value = formatDate(firstDay);
        if (endDateInput)   endDateInput.value   = formatDate(lastDay);
        if (ticketInput)    ticketInput.value     = "";
        if (actionSelect)   actionSelect.value    = "";
        if (actorSelect)    actorSelect.value      = "";

        // Highlight "Tháng này" preset
        presetBtns.forEach(b => b.classList.remove("active"));
        document.querySelector(".preset-btn[data-preset='thismonth']")?.classList.add("active");

        if (pageNumberInput) pageNumberInput.value = 1;
        document.getElementById("orderLogFilterForm").submit();
    };

    // ── KPI quick-filter toggle ──────────────────────────────────────────
    // Clicking KPI cards sets the action filter and re-submits
    window.toggleKpiFilter = function (filterValue) {
        if (!actionSelect) return;

        const isSameFilter = actionSelect.value === filterValue;
        actionSelect.value = isSameFilter ? "" : filterValue;

        // Visual feedback on KPI cards
        document.getElementById("kpiPendingCard")?.classList.remove("is-active");
        document.getElementById("kpiAnomalyCard")?.classList.remove("is-active");
        document.getElementById("pendingBadge")?.classList.remove("active");

        if (!isSameFilter) {
            if (filterValue === "pending") {
                document.getElementById("kpiPendingCard")?.classList.add("is-active");
                document.getElementById("pendingBadge")?.classList.add("active");
            } else if (filterValue === "cancelled") {
                document.getElementById("kpiAnomalyCard")?.classList.add("is-active");
            }
        }

        if (pageNumberInput) pageNumberInput.value = 1;
        document.getElementById("orderLogFilterForm").submit();
    };

    // ── Date Presets ─────────────────────────────────────────────────────
    presetBtns.forEach(btn => {
        btn.addEventListener("click", function () {
            presetBtns.forEach(b => b.classList.remove("active"));
            this.classList.add("active");

            const preset = this.getAttribute("data-preset");
            const today  = new Date();
            let start    = new Date();
            let end      = new Date();

            switch (preset) {
                case "today":
                    start = end = today;
                    break;

                case "yesterday":
                    start = end = new Date(today);
                    start.setDate(today.getDate() - 1);
                    end = new Date(start);
                    break;

                case "thisweek": {
                    const dow = today.getDay();             // 0=Sun
                    const diffToMon = dow === 0 ? -6 : 1 - dow;
                    start = new Date(today);
                    start.setDate(today.getDate() + diffToMon);
                    end = new Date(start);
                    end.setDate(start.getDate() + 6);
                    break;
                }

                case "thismonth":
                    start = new Date(today.getFullYear(), today.getMonth(), 1);
                    end   = new Date(today.getFullYear(), today.getMonth() + 1, 0);
                    break;

                case "lastmonth":
                    start = new Date(today.getFullYear(), today.getMonth() - 1, 1);
                    end   = new Date(today.getFullYear(), today.getMonth(), 0);
                    break;

                case "custom":
                    // Do nothing — let user pick manually
                    return;
            }

            if (startDateInput) startDateInput.value = formatDate(start);
            if (endDateInput)   endDateInput.value   = formatDate(end);

            if (pageNumberInput) pageNumberInput.value = 1;
            document.getElementById("orderLogFilterForm").submit();
        });
    });

});
