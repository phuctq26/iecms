document.addEventListener("DOMContentLoaded", function () {
    const supplierContainer = document.getElementById("supplierDropdownContainer");
    const supplierTrigger = document.getElementById("supplierSelectTrigger");
    const supplierOptions = document.querySelectorAll("#supplierSelectOptions .custom-select-option");
    const supplierHiddenInput = document.getElementById("supplierSelect");

    const skuInputSection = document.getElementById("skuInputSection");
    const skuOptionsUl = document.getElementById("skuSelectOptions");
    const skuTrigger = document.getElementById("skuSelectTrigger");
    const skuHiddenInput = document.getElementById("skuSelect");

    const supplierAlertText = document.getElementById("supplierAlertText");
    const quantityInput = document.getElementById("quantityInput");
    const itemNoteInput = document.getElementById("itemNoteInput");
    const btnAddItem = document.getElementById("btnAddItem");

    // 1. LẮNG NGHE SỰ KIỆN CHỌN SUPPLIER
    supplierOptions.forEach(option => {
        option.addEventListener("click", function () {
            const supplierId = this.getAttribute("data-value");
            const supplierName = this.querySelector(".fw-semibold").textContent;

            // Cập nhật giao diện Supplier được chọn
            supplierHiddenInput.value = supplierId;
            supplierTrigger.querySelector(".selected-text").textContent = supplierName;
            supplierTrigger.querySelector(".selected-text").classList.remove("text-muted");
            supplierContainer.classList.remove("show");

            // Reset dropdown SKU về trạng thái ban đầu để tránh người dùng add nhầm hàng cũ
            resetSkuDropdownSelection();

            // Gọi AJAX về server để lấy danh sách sản phẩm mới
            fetchSkusBySupplier(supplierId);
        });
    });

    // 2. HÀM GỬI AJAX FETCH SKUS TỪ SERVER
    function fetchSkusBySupplier(supplierId) {
        // Hiển thị trạng thái đang tải dữ liệu cho chuyên nghiệp
        skuTrigger.querySelector(".selected-text").textContent = "Đang tải sản phẩm từ nhà cung cấp...";

        fetch(`/coordinator/purchase-orders/create/api/skus?supplierId=${supplierId}`)
            .then(response => {
                if (!response.ok) throw new Error("Không thể kết nối đến máy chủ");
                return response.json();
            })
            .then(skuList => {
                // Xóa bỏ danh sách SKU cũ trong <ul>
                skuOptionsUl.innerHTML = "";

                if (skuList.length === 0) {
                    skuOptionsUl.innerHTML = `<li class="text-muted text-center p-3 small">Nhà cung cấp này hiện chưa có mặt hàng nào.</li>`;
                    skuTrigger.querySelector(".selected-text").textContent = "-- Không có sản phẩm phù hợp --";
                    return;
                }

                // Duyệt danh sách SkuListDTO phẳng nhận từ Server
                skuList.forEach(sku => {
                    const li = document.createElement("li");
                    li.className = "custom-select-option";

                    // Gán các thuộc tính data từ DTO phẳng
                    li.setAttribute("data-value", sku.id);
                    li.setAttribute("data-code", sku.code);
                    li.setAttribute("data-name", sku.productName); // Đã phẳng hóa
                    li.setAttribute("data-variant", `${sku.colorName} / ${sku.sizeName}`); // Đã phẳng hóa
                    // Tùy chọn: Nếu DTO không có price, bạn có thể truyền tạm hoặc bỏ qua nếu mục số 3 không dùng đến giá gốc hiển thị
                    li.setAttribute("data-search", `${sku.productName} ${sku.code}`.toLowerCase());

                    // Tạo layout HTML bên trong li bám theo các trường của SkuListDTO
                    li.innerHTML = `
                                    <div class="d-flex justify-content-between align-items-center">
                                        <div class="d-flex align-items-center">
                                            ${sku.imageUrl ? `<img src="${sku.imageUrl}" class="rounded me-2" style="width: 32px; height: 32px; object-fit: cover;">` : ''}
                                            <div>
                                                <div class="fw-semibold text-dark">${sku.productName}</div>
                                                    <small class="text-muted">
                                                        <span class="badge bg-secondary-subtle text-secondary small me-1">${sku.productCode}</span>
                                                        <span>${sku.code}</span> • 
                                                        Màu/Cỡ: <span class="fw-medium">${sku.colorName}/${sku.sizeName}</span>
                                                    </small>
                                                </div>
                                            </div>
                                        </div>`;

                    // Sự kiện Click cho thẻ li để điền ngược vào trigger mục số 3
                    li.addEventListener("click", function (e) {
                        e.stopPropagation();
                        skuHiddenInput.value = this.getAttribute("data-value");

                        // Hiển thị tên sản phẩm kèm mã SKU lên thanh chọn cho rõ ràng
                        skuTrigger.querySelector(".selected-text").textContent = `${sku.productName} (${sku.code})`;
                        skuTrigger.querySelector(".selected-text").classList.remove("text-muted");
                        document.getElementById("skuDropdownContainer").classList.remove("show");
                    });

                    // Đẩy li vào ul
                    skuOptionsUl.appendChild(li);
                });

                // Mở khóa mục số 3 (Nhập mặt hàng đưa vào đơn)
                unlockSkuSection();
            })
            .catch(error => {
                console.error("Lỗi:", error);
                skuTrigger.querySelector(".selected-text").textContent = "Lỗi tải sản phẩm, vui lòng thử lại!";
            });
    }

    // 3. HÀM MỞ KHÓA MỤC NHẬP HÀNG
    function unlockSkuSection() {
        skuInputSection.classList.remove("pe-none", "opacity-50");
        if (supplierAlertText) supplierAlertText.style.display = "none";

        skuTrigger.querySelector(".selected-text").textContent = "-- Chọn biến thể SKU cần nhập --";
        skuTrigger.querySelector(".selected-text").classList.add("text-muted");

        quantityInput.removeAttribute("disabled");
        itemNoteInput.removeAttribute("disabled");
        btnAddItem.removeAttribute("disabled");
    }

    // 4. HÀM RESET MỤC CHỌN SKU
    function resetSkuDropdownSelection() {
        skuHiddenInput.value = "";
        skuTrigger.querySelector(".selected-text").textContent = "-- Chọn biến thể SKU cần nhập --";
        skuTrigger.querySelector(".selected-text").classList.add("text-muted");
    }
});

document.addEventListener("DOMContentLoaded", async function () {

    // Băm chuỗi (SHA-256) và biến đổi thành chuỗi 20 ký tự
    async function generate20CharHash(text) {
        // 1. Chuyển chuỗi văn bản thành mảng byte (Uint8Array)
        const msgBuffer = new TextEncoder().encode(text);

        // 2. Thực hiện băm dữ liệu bằng thuật toán SHA-256
        const hashBuffer = await crypto.subtle.digest('SHA-256', msgBuffer);

        // 3. Chuyển đổi mảng byte băm được thành chuỗi Hexadecimal thông thường
        const hashArray = Array.from(new Uint8Array(hashBuffer));
        const hashHex = hashArray.map(b => b.toString(16).padStart(2, '0')).join('');

        // 4. Định dạng và cắt chuỗi: Lấy tiền tố 'PO-' (3 ký tự) + 17 ký tự hash đầu tiên
        // Hoặc nếu bạn muốn 20 ký tự hoàn toàn là mã hash, hãy sửa thành: return hashHex.substring(0, 20).toUpperCase();
        const prefix = "PO-";
        const hashPart = hashHex.substring(0, 20 - prefix.length).toUpperCase();

        return prefix + hashPart;
    }

    // Hàm thu thập thông tin và áp dụng mã băm lên giao diện
    async function applyGeneratedPoCode() {
        const poCodeInput = document.getElementById("poCode");
        const createdByInput = document.getElementById("createdBy");
        const createdDateInput = document.getElementById("createdDate");

        if (!poCodeInput || !createdByInput || !createdDateInput) return;

        // Thu thập thông tin gốc: "Người tạo + Thời gian" (Ví dụ: "coordinator_test-15/06/2026 16:00")
        const username = createdByInput.value.trim().toLowerCase();
        const timestamp = createdDateInput.value.trim();
        const rawData = `${username}-${timestamp}`;

        // Sinh mã hash 20 ký tự từ thông tin trên
        const finalPoCode = await generate20CharHash(rawData);

        // Đẩy mã vào ô input hiển thị
        poCodeInput.value = finalPoCode;
    }

    // Chạy hàm sinh mã băm ngay khi load xong trang tĩnh
    await applyGeneratedPoCode();

});

document.addEventListener("DOMContentLoaded", function () {
    const container = document.getElementById("supplierDropdownContainer");
    const trigger = document.getElementById("supplierSelectTrigger");
    const dropdown = document.getElementById("supplierSelectDropdown");
    const searchInput = document.getElementById("supplierSearchInput");
    const options = document.querySelectorAll("#supplierSelectOptions .custom-select-option");
    const hiddenInput = document.getElementById("supplierSelect");
    const selectedText = trigger.querySelector(".selected-text");

    // 1. Sự kiện bấm vào để đóng/mở Dropdown
    trigger.addEventListener("click", function (e) {
        e.stopPropagation(); // Ngăn chặn sự kiện nổi bọt lên document
        container.classList.toggle("show");

        // Tự động focus vào ô tìm kiếm khi mở ra
        if (container.classList.contains("show")) {
            searchInput.focus();
        }
    });

    // 2. Sự kiện chọn một nhà cung cấp từ danh sách
    options.forEach(option => {
        option.addEventListener("click", function (e) {
            e.stopPropagation();

            const value = this.getAttribute("data-value");
            const name = this.querySelector(".fw-semibold").textContent;

            // Cập nhật giá trị vào input hidden và cập nhật text hiển thị
            hiddenInput.value = value;
            selectedText.textContent = name;
            selectedText.classList.remove("text-muted"); // Đổi màu chữ sang tối hơn

            // Đóng dropdown sau khi chọn xong
            container.classList.remove("show");

            // Nếu bạn có viết hàm mở khóa vùng nhập SKU (như bài trước), hãy gọi ở đây:
            // if (typeof unlockSkuSection === "function") unlockSkuSection();
        });
    });

    // 3. Logic Tìm kiếm nhanh (Filter) nhà cung cấp dựa vào thuộc tính th:data-search
    searchInput.addEventListener("input", function () {
        const filterValue = this.value.trim().toLowerCase();

        options.forEach(option => {
            const searchData = option.getAttribute("data-search").toLowerCase();
            if (searchData.includes(filterValue)) {
                option.style.setProperty("display", "block", "important");
            } else {
                option.style.setProperty("display", "none", "important");
            }
        });
    });

    // Ngăn chặn đóng dropdown khi đang click vào ô tìm kiếm hoặc bên trong dropdown
    dropdown.addEventListener("click", function (e) {
        e.stopPropagation();
    });

    // 4. Click ra ngoài vùng chọn thì tự động đóng dropdown lại
    document.addEventListener("click", function () {
        container.classList.remove("show");
    });
});