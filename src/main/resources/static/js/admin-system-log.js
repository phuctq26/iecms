/**
 * admin-system-log.js
 * Quản lý khởi tạo TomSelect cho trang Nhật ký hệ thống (Admin System Log)
 */
document.addEventListener("DOMContentLoaded", function() {
    const actionSelect = document.getElementById("actionTypes");
    if (actionSelect && typeof TomSelect !== "undefined") {
        new TomSelect("#actionTypes", {
            plugins: ['remove_button'],
            create: false,
            maxItems: null,
            placeholder: "Tất cả hành động",
            allowEmptyOption: true
        });
    }
});
