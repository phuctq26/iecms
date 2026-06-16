document.addEventListener("DOMContentLoaded", async function () {
    // ── 1. ĐỊNH VỊ CÁC THÀNH PHẦN GIAO DIỆN CHUNG ──
    const supplierContainer = document.getElementById("supplierDropdownContainer");
    const supplierTrigger = document.getElementById("supplierSelectTrigger");
    const supplierDropdown = document.getElementById("supplierSelectDropdown");
    const supplierOptions = document.querySelectorAll("#supplierSelectOptions .custom-select-option");
    const supplierHiddenInput = document.getElementById("supplierSelect");
    const supplierSearchInput = document.getElementById("supplierSearchInput");

    const skuDropdownContainer = document.getElementById("skuDropdownContainer");
    const skuTrigger = document.getElementById("skuSelectTrigger");
    const skuDropdown = document.getElementById("skuSelectDropdown");
    const skuOptionsUl = document.getElementById("skuSelectOptions");
    const skuHiddenInput = document.getElementById("skuSelectHidden"); // Khớp ID đã sửa ở HTML
    const skuSearchInput = document.getElementById("skuSearchInput");
    const skuInputSection = document.getElementById("skuInputSection");

    const supplierAlertText = document.getElementById("supplierAlertText");
    const quantityInput = document.getElementById("quantityInput");
    const itemNoteInput = document.getElementById("itemNoteInput");
    const btnAddItem = document.getElementById("btnAddItem");

    // ── 2. LOGIC ĐIỀU KHIỂN ĐƠN PO (MÃ BĂM SHA-256) ──
    async function generate20CharHash(text) {
        const msgBuffer = new TextEncoder().encode(text);
        const hashBuffer = await crypto.subtle.digest('SHA-256', msgBuffer);
        const hashArray = Array.from(new Uint8Array(hashBuffer));
        const hashHex = hashArray.map(b => b.toString(16).padStart(2, '0')).join('');

        const prefix = "PO-";
        const hashPart = hashHex.substring(0, 20 - prefix.length).toUpperCase();
        return prefix + hashPart;
    }

    async function applyGeneratedPoCode() {
        const poCodeInput = document.getElementById("poCode");
        const createdByInput = document.getElementById("createdBy");
        const createdDateInput = document.getElementById("createdDate");

        if (!poCodeInput || !createdByInput || !createdDateInput) return;

        const username = createdByInput.value.trim().toLowerCase();
        const timestamp = createdDateInput.value.trim();
        const rawData = `${username}-${timestamp}`;

        const finalPoCode = await generate20CharHash(rawData);
        poCodeInput.value = finalPoCode;
    }
    // Thực thi sinh mã tự động ngay khi load trang
    await applyGeneratedPoCode();


    // ── 3. LOGIC SỰ KIỆN CHO DROPDOWN NHÀ CUNG CẤP (SUPPLIER) ──
    triggerToggleDropdown(supplierTrigger, supplierContainer, supplierSearchInput, skuDropdownContainer);

    supplierOptions.forEach(option => {
        option.addEventListener("click", function (e) {
            e.stopPropagation();
            const supplierId = this.getAttribute("data-value");
            const supplierName = this.querySelector(".fw-semibold").textContent;

            // Cập nhật giao diện Supplier được chọn
            supplierHiddenInput.value = supplierId;
            supplierTrigger.querySelector(".selected-text").textContent = supplierName;
            supplierTrigger.querySelector(".selected-text").classList.remove("text-muted");
            supplierContainer.classList.remove("show");

            // Reset dropdown SKU về trạng thái ban đầu để tránh người dùng chọn nhầm hàng cũ
            resetSkuDropdownSelection();

            // Gọi AJAX về server lấy dữ liệu biến thể SKU mới
            fetchSkusBySupplier(supplierId);
        });
    });

    // Bộ lọc tìm kiếm nhanh nhà cung cấp
    if (supplierSearchInput) {
        supplierSearchInput.addEventListener("input", function () {
            const filterValue = this.value.trim().toLowerCase();
            supplierOptions.forEach(option => {
                const searchData = option.getAttribute("data-search").toLowerCase();
                option.style.setProperty("display", searchData.includes(filterValue) ? "block" : "none", "important");
            });
        });
    }


    // ── 4. LOGIC SỰ KIỆN CHO DROPDOWN MẶT HÀNG BIẾN THỂ (SKU) ──
    skuTrigger.addEventListener("click", function (e) {
        // Nếu section đang bị khóa (chưa chọn supplier) thì chặn không cho mở
        if (skuInputSection.classList.contains("pe-none")) return;

        e.stopPropagation();
        skuDropdownContainer.classList.toggle("show");
        supplierContainer.classList.remove("show"); // Đóng Supplier dropdown lại

        if (skuDropdownContainer.classList.contains("show") && skuSearchInput) {
            skuSearchInput.value = "";
            // Reset hiển thị toàn bộ option khi mở ra
            skuOptionsUl.querySelectorAll(".custom-select-option").forEach(li => li.style.display = "block");
            setTimeout(() => skuSearchInput.focus(), 50);
        }
    });

    // Bộ lọc tìm kiếm nhanh SKU động thời gian thực
    if (skuSearchInput) {
        skuSearchInput.addEventListener("input", function () {
            const filterValue = this.value.trim().toLowerCase();
            const dynamicSkuOptions = skuOptionsUl.querySelectorAll(".custom-select-option");

            dynamicSkuOptions.forEach(option => {
                const searchData = option.getAttribute("data-search") ? option.getAttribute("data-search").toLowerCase() : "";
                option.style.setProperty("display", searchData.includes(filterValue) ? "block" : "none", "important");
            });
        });
    }


    // ── 5. HÀM FETCH AJAX SKU TỪ SERVER VÀ XỬ LÝ LẮNG NGHE ĐỘNG ──
    function fetchSkusBySupplier(supplierId) {
        skuTrigger.querySelector(".selected-text").textContent = "Đang tải sản phẩm từ nhà cung cấp...";

        fetch(`/coordinator/purchase-orders/create/api/skus?supplierId=${supplierId}`)
            .then(response => {
                if (!response.ok) throw new Error("Không thể kết nối đến máy chủ");
                return response.json();
            })
            .then(skuList => {
                skuOptionsUl.innerHTML = "";

                if (skuList.length === 0) {
                    skuOptionsUl.innerHTML = `<li class="text-muted text-center p-3 small">Nhà cung cấp này hiện chưa có mặt hàng nào.</li>`;
                    skuTrigger.querySelector(".selected-text").textContent = "-- Không có sản phẩm phù hợp --";
                    return;
                }

                // Duyệt danh sách JSON từ API phẳng để tạo DOM động
                skuList.forEach(sku => {
                    const li = document.createElement("li");
                    li.className = "custom-select-option";

                    // Thiết lập các thuộc tính dữ liệu
                    li.setAttribute("data-value", sku.id);
                    li.setAttribute("data-code", sku.code);
                    li.setAttribute("data-name", sku.productName);
                    li.setAttribute("data-variant", `${sku.colorName} / ${sku.sizeName}`);
                    li.setAttribute("data-search", `${sku.productName} ${sku.code}`.toLowerCase());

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

                    // Gắn sự kiện click CHỌN SKU ĐỘNG trực tiếp khi phần tử được sinh ra
                    li.addEventListener("click", function (e) {
                        e.stopPropagation();

                        skuHiddenInput.value = this.getAttribute("data-value");
                        skuTrigger.querySelector(".selected-text").textContent = `${sku.productName} (${sku.code})`;
                        skuTrigger.querySelector(".selected-text").classList.remove("text-muted");

                        skuDropdownContainer.classList.remove("show");
                    });

                    skuOptionsUl.appendChild(li);
                });

                // Kích hoạt mở khóa section nhập số lượng
                unlockSkuSection();
            })
            .catch(error => {
                console.error("Lỗi:", error);
                skuTrigger.querySelector(".selected-text").textContent = "Lỗi tải sản phẩm, vui lòng thử lại!";
            });
    }


    // ── 6. CÁC HÀM TIỆN ÍCH HỖ TRỢ ĐỔI TRẠNG THÁI GIAO DIỆN ──
    function triggerToggleDropdown(triggerEl, containerEl, searchInputEl, otherContainerEl) {
        triggerEl.addEventListener("click", function (e) {
            e.stopPropagation();
            containerEl.classList.toggle("show");
            if (otherContainerEl) otherContainerEl.classList.remove("show");

            if (containerEl.classList.contains("show") && searchInputEl) {
                searchInputEl.value = "";
                setTimeout(() => searchInputEl.focus(), 50);
            }
        });
    }

    function unlockSkuSection() {
        skuInputSection.classList.remove("pe-none", "opacity-50");
        if (supplierAlertText) supplierAlertText.style.display = "none";

        skuTrigger.querySelector(".selected-text").textContent = "-- Chọn biến thể SKU cần nhập --";
        skuTrigger.querySelector(".selected-text").classList.add("text-muted");

        quantityInput.removeAttribute("disabled");
        itemNoteInput.removeAttribute("disabled");
        btnAddItem.removeAttribute("disabled");
    }

    function resetSkuDropdownSelection() {
        skuHiddenInput.value = "";
        skuTrigger.querySelector(".selected-text").textContent = "-- Chọn biến thể SKU cần nhập --";
        skuTrigger.querySelector(".selected-text").classList.add("text-muted");
        skuOptionsUl.innerHTML = "";
    }

    // Chặn đóng dropdown khi nhấn trực tiếp vào khoảng trống bên trong bảng nội dung
    if (supplierDropdown) supplierDropdown.addEventListener("click", (e) => e.stopPropagation());
    if (skuDropdown) skuDropdown.addEventListener("click", (e) => e.stopPropagation());

    // Click ra ngoài vùng chọn bất kỳ đâu trên màn hình thì tự động thu hồi toàn bộ Dropdown
    document.addEventListener("click", function () {
        supplierContainer.classList.remove("show");
        skuDropdownContainer.classList.remove("show");
    });
});