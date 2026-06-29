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

    if (type === "LETTER" && !/^[A-Za-z]+$/.test(name)) {
        showModalError("Size chữ chỉ được phép nhập ký tự chữ!");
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
            // 3. Gọi callback toàn cục của trang hiện tại để đồng bộ giao diện và state
            if (typeof window.quickAddSizeCallback === "function") {
                window.quickAddSizeCallback(newSize);
            }

            // 4. Dọn dẹp ô nhập liệu & Đóng Modal
            nameInput.value = "";
            const modalElement = document.getElementById("addSizeModal");

            // Giả lập click nút Close của Modal để kích hoạt cơ chế dọn dẹp chuẩn của Bootstrap
            const closeBtn = modalElement.querySelector('[data-bs-dismiss="modal"]');
            if (closeBtn) {
                closeBtn.click();
            } else {
                const modalInstance = bootstrap.Modal.getInstance(modalElement) || new bootstrap.Modal(modalElement);
                modalInstance.hide();
            }

            // Phòng vệ: Dọn dẹp triệt để backdrop đen nếu Bootstrap bị lỗi nạp chồng
            setTimeout(() => {
                document.querySelectorAll('.modal-backdrop').forEach(el => el.remove());
                document.body.classList.remove('modal-open');
                document.body.style.overflow = '';
                document.body.style.paddingRight = '';
            }, 150);
        })
        .catch(error => {
            showModalError(error.message || "Có lỗi xảy ra khi lưu kích cỡ!");
        });

    function showModalError(msg) {
        errorDiv.textContent = msg;
        errorDiv.style.display = "block";
    }
}
