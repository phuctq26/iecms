document.addEventListener("DOMContentLoaded", function() {
    flatpickr("#dateRange", {
        mode: "range",
        dateFormat: "d/m/Y",
        locale: "vn",
        allowInput: false
    });
});