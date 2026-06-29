
function ajaxSubmitSeason() {
    const nameInput = document.getElementById("modalSeasonName");
    const errorDiv = document.getElementById("modalSeasonError");

    const name = nameInput.value.trim();
    // 1.Validation
    if (!name) {
        showModalError("Vui lòng nhập tên mùa vụ!");
        return;
    }

    errorDiv.style.display = "none";

    // Lấy CSRF token của Spring Security
    const csrfToken = document.querySelector('input[name="_csrf"]')?.value;

    // 2. Gửi request POST ngầm lên API
    fetch(`/manager/products/quick-create-season?name=${encodeURIComponent(name)}`, {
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
        .then(newSeason => {
            // 3. Gọi callback toàn cục của trang hiện tại để đồng bộ giao diện và state
            if (typeof window.quickAddSeasonCallback === "function") {
                window.quickAddSeasonCallback(newSeason);
            }

            // 4. Dọn dẹp ô nhập liệu & Đóng Modal
            nameInput.value = "";
            const modalElement = document.getElementById("addSeasonModal");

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
            showModalError(error.message || "Có lỗi xảy ra khi lưu mùa vụ!");
        });

    function showModalError(msg) {
        errorDiv.textContent = msg;
        errorDiv.style.display = "block";
    }
}
