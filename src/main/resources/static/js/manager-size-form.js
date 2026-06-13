// src/main/resources/static/js/quick-add-size.js

function ajaxSubmitSize() {
    const nameInput = document.getElementById("modalSizeName");
    const typeInput = document.getElementById("modalSizeType");
    const errorDiv = document.getElementById("modalSizeError");

    const name = nameInput.value.trim().toUpperCase();
    const type = typeInput.value;

    // 1. Client Validation
    if (!name) {
        showModalError("Vui lòng nhập giá trị kích cỡ!");
        return;
    }

    if (type === "NUMBER" && !/^\d+$/.test(name)) {
        showModalError("Size số chỉ được phép nhập ký tự số!");
        return;
    }
    errorDiv.style.display = "none";

    // Lấy CSRF token của Spring Security
    const csrfToken = document.querySelector('input[name="_csrf"]')?.value;

    // 2. Gửi request POST ngầm lên API
    fetch(`/manager/products/quick-create-size?name=${encodeURIComponent(name)}&type=${type}`, {
        method: "POST",
        headers: {
            "X-CSRF-TOKEN": csrfToken
        }
    })
        .then(response => {
            if (!response.ok) {
                return response.text().then(text => { throw new Error(text) });
            }
            return response.json();
        })
        .then(newSize => {
            // 3. Phân nhánh xử lý cập nhật giao diện tùy theo trang hiện tại

            // TRƯỜNG HỢP A: Trang thêm Sản phẩm (Product Form - sử dụng danh sách Checkbox)
            const letterContainer = document.getElementById("letter-sizes-container");
            const numberContainer = document.getElementById("number-sizes-container");

            if (letterContainer && numberContainer) {
                // Xác định container đích cần chèn
                const container = (newSize.type === "LETTER") ? letterContainer : numberContainer;
                const uniqueId = `sz-custom-${newSize.id}`;

                // Nếu hàm createSizeBadge có sẵn toàn cục từ manager-product-form.js
                if (typeof createSizeBadge === "function") {
                    createSizeBadge(newSize.name, uniqueId, container, true);
                } else {
                    // Đề phòng trường hợp hàm không nằm trong scope toàn cục, tự tạo phần tử HTML chèn vào
                    insertBadgeHtml(newSize.name, uniqueId, container);
                }

                // Tự động đẩy tên kích cỡ mới này vào mảng lựa chọn và kích hoạt tính toán biến thể
                if (typeof selectedSizes !== "undefined") {
                    if (!selectedSizes.includes(newSize.name)) {
                        selectedSizes.push(newSize.name);
                    }
                    if (typeof triggerGeneration === "function") {
                        triggerGeneration();
                    }
                }
            }

            // TRƯỜNG HỢP B: Trang thêm biến thể lẻ (SKU Form - sử dụng thẻ <select> dropdown)
            const sizeSelect = document.getElementById("sizeSelect");
            if (sizeSelect) {
                const newOption = new Option(newSize.name, newSize.id, true, true);
                sizeSelect.add(newOption);
                sizeSelect.dispatchEvent(new Event("change"));
            }

            // 4. Dọn dẹp ô nhập liệu & Đóng Modal
            nameInput.value = "";
            const modalElement = document.getElementById("addSizeModal");
            const modalInstance = bootstrap.Modal.getInstance(modalElement);
            if (modalInstance) {
                modalInstance.hide();
            }
        })
        .catch(error => {
            showModalError(error.message || "Có lỗi xảy ra khi lưu kích cỡ!");
        });

    function showModalError(msg) {
        errorDiv.textContent = msg;
        errorDiv.style.display = "block";
    }
}

// Hàm phụ tự sinh Badge nếu hàm gốc của trang bị giới hạn phạm vi (Scope)
function insertBadgeHtml(sizeName, id, container) {
    const checkbox = document.createElement("input");
    checkbox.type = "checkbox";
    checkbox.className = "size-checkbox";
    checkbox.id = id;
    checkbox.value = sizeName;
    checkbox.checked = true;

    const label = document.createElement("label");
    label.className = "size-badge-label";
    label.htmlFor = id;
    label.textContent = sizeName;

    checkbox.addEventListener("change", function () {
        if (this.checked) {
            if (!selectedSizes.includes(sizeName)) selectedSizes.push(sizeName);
        } else {
            selectedSizes = selectedSizes.filter(s => s !== sizeName);
        }
        if (typeof triggerGeneration === "function") triggerGeneration();
    });

    container.appendChild(checkbox);
    container.appendChild(label);
}
window.quickAddSizeCallback = function (newSize) {
    // Cập nhật danh sách rawSizes để tìm đúng ID khi sinh SKU
    if (typeof rawSizes !== 'undefined' && Array.isArray(rawSizes)) {
        if (!rawSizes.some(s => s.id === newSize.id)) {
            rawSizes.push(newSize);
        }
    }

    const letterContainer = document.getElementById("letter-sizes-container");
    const numberContainer = document.getElementById("number-sizes-container");
    if (letterContainer && numberContainer) {
        const container = (newSize.type === "LETTER") ? letterContainer : numberContainer;
        const uniqueId = `sz-custom-${newSize.id}`;
        createSizeBadge(newSize.name, uniqueId, container, true);
    }

    if (!selectedSizes.includes(newSize.name)) {
        selectedSizes.push(newSize.name);
    }
    triggerGeneration();
}