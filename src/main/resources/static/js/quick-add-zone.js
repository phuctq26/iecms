
function ajaxSubmitZone() {
    const nameInput = document.getElementById("modalZoneName");
    const disInput = document.getElementById("modalZoneDiscription");
    const errorDiv = document.getElementById("modalZoneError");

    const name = nameInput.value.trim();
    // 1.Validation
    if (!name) {
        showModalError("Vui lòng nhập kệ kho!");
        return;
    }
    if (/^\d+$/.test(name)) {
        showModalError("Vui lòng nhập kệ kho bằng chữ!");
        return;
    }

    const dis = disInput.value.trim();

    errorDiv.style.display = "none";

    // Lấy CSRF token của Spring Security
    const csrfToken = document.querySelector('input[name="_csrf"]')?.value;

    // 2. Gửi request POST ngầm lên API
    fetch(`/manager/products/quick-create-zone?name=${encodeURIComponent(name)}&dis=${encodeURIComponent(dis)}`, {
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
        .then(newZone => {
            // 3. Gọi callback toàn cục của trang hiện tại để đồng bộ giao diện và state
            if (typeof window.quickAddZoneCallback === "function") {
                window.quickAddZoneCallback(newZone);
            }

            // 4. Dọn dẹp ô nhập liệu & Đóng Modal
            nameInput.value = "";
            disInput.value = " ";
            const modalElement = document.getElementById("addZoneModal");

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
            showModalError(error.message || "Có lỗi xảy ra khi lưu kệ kho!");
        });

    function showModalError(msg) {
        errorDiv.textContent = msg;
        errorDiv.style.display = "block";
    }
}
