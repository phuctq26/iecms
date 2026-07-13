/**
 * INVENTORY LOG — FRONTEND BEHAVIOR SYSTEM
 * Directs filter inputs, presets, pagination, and KPI selections 
 * to submit the search form to the backend Controller.
 */

document.addEventListener("DOMContentLoaded", function () {
    // Select filter elements
    const startDateInput = document.getElementById("startDate");
    const endDateInput = document.getElementById("endDate");
    const skuCodeInput = document.getElementById("skuCode");
    const logTypeSelect = document.getElementById("logType");
    const actorSelect = document.getElementById("actorFilter");
    const refCodeInput = document.getElementById("refCode");

    // Page state inputs
    const pageNumberInput = document.getElementById("pageNumber");
    const pageSizeInput = document.getElementById("pageSizeVal");

    // Preset buttons
    const presetBtns = document.querySelectorAll(".preset-btn");



    // Global utility to format date into yyyy-mm-dd
    function formatDate(date) {
        const yyyy = date.getFullYear();
        const mm = String(date.getMonth() + 1).padStart(2, '0');
        const dd = String(date.getDate()).padStart(2, '0');
        return `${yyyy}-${mm}-${dd}`;
    }

    // Submit Search Form to apply filters
    window.applyFilters = function () {
        if (pageNumberInput) {
            pageNumberInput.value = 1; // Reset to page 1 on new filter search
        }
        document.getElementById("inventoryLogFilterForm").submit();
    };

    // Change current page in pagination
    window.changePage = function (pageNum) {
        if (pageNumberInput) {
            pageNumberInput.value = pageNum;
            document.getElementById("inventoryLogFilterForm").submit();
        }
    };

    // Change current page size
    window.changePageSize = function (sizeVal) {
        if (pageSizeInput && pageNumberInput) {
            pageSizeInput.value = sizeVal;
            pageNumberInput.value = 1;
            document.getElementById("inventoryLogFilterForm").submit();
        }
    };

    // Clear all filters and reload page
    window.clearFilters = function () {
        const now = new Date();
        const firstDay = new Date(now.getFullYear(), now.getMonth(), 1);
        const lastDay  = new Date(now.getFullYear(), now.getMonth() + 1, 0);
        startDateInput.value = formatDate(firstDay);
        endDateInput.value   = formatDate(lastDay);
        skuCodeInput.value   = "";
        logTypeSelect.value  = "";
        actorSelect.value    = "";
        refCodeInput.value   = "";

        // Highlight nút "Tháng này"
        presetBtns.forEach(b => b.classList.remove("active"));
        document.querySelector(".preset-btn[data-preset='thismonth']")?.classList.add("active");

        if (pageNumberInput) {
            pageNumberInput.value = 1;
        }

        document.getElementById("inventoryLogFilterForm").submit();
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
                    const dayOfWeek = today.getDay(); // 0=Sun, 1=Mon, ...
                    const diffToMonday = dayOfWeek === 0 ? -6 : 1 - dayOfWeek;
                    const monday = new Date(today.getFullYear(), today.getMonth(), today.getDate() + diffToMonday);
                    const sunday = new Date(monday.getFullYear(), monday.getMonth(), monday.getDate() + 6);
                    start = monday;
                    end = sunday;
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
                    return; // Let user fill custom fields
            }

            startDateInput.value = formatDate(start);
            endDateInput.value = formatDate(end);
            applyFilters();
        });
    });
});
