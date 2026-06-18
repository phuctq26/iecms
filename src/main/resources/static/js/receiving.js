/* IECMS WMS - Staff PO Receiving Custom JS Validation */

document.addEventListener("DOMContentLoaded", function () {
    const form = document.getElementById("receivingForm");
    if (form) {
        form.addEventListener("submit", function (event) {
            let hasError = false;
            let errorMessage = "";

            // Reset previous alert
            const alertBox = document.getElementById("clientErrorAlert");
            if (alertBox) {
                alertBox.classList.add("d-none");
            }

            const rows = form.querySelectorAll("tbody tr");
            rows.forEach(row => {
                const actualInput = row.querySelector(".actual-qty");
                const defectiveInput = row.querySelector(".defective-qty");
                const sku = actualInput.getAttribute("data-sku");

                const actualVal = parseInt(actualInput.value, 10) || 0;
                const defectiveVal = parseInt(defectiveInput.value, 10) || 0;
                const orderedVal = parseInt(actualInput.getAttribute("data-ordered"), 10) || 0;

                if (actualVal < 0) {
                    hasError = true;
                    errorMessage = `Mã ${sku}: Số lượng thực nhận không được nhỏ hơn 0!`;
                } else if (defectiveVal < 0) {
                    hasError = true;
                    errorMessage = `Mã ${sku}: Số lượng hàng lỗi không được nhỏ hơn 0!`;
                } else if (actualVal + defectiveVal > orderedVal) {
                    hasError = true;
                    errorMessage = `Mã ${sku}: Tổng số lượng thực nhận và hàng lỗi (${actualVal + defectiveVal}) không được vượt quá số lượng đặt hàng (${orderedVal})!`;
                } else if (actualVal === 0 && defectiveVal === 0) {
                    const noteInput = row.querySelector(".item-note");
                    if (!noteInput || noteInput.value.trim() === '') {
                        hasError = true;
                        errorMessage = `Mã ${sku}: Khi số lượng nhận và lỗi đều là 0, vui lòng nhập ghi chú lý do!`;
                    }
                }
            });

            if (hasError) {
                event.preventDefault();

                // Set the error text
                const errorMsgSpan = document.getElementById("clientErrorMessage");
                if (errorMsgSpan) {
                    errorMsgSpan.textContent = errorMessage;
                }

                // Show the alert box
                if (alertBox) {
                    alertBox.classList.remove("d-none");
                    // Scroll smoothly to top
                    window.scrollTo({ top: 0, behavior: 'smooth' });
                }
            }
            if (!hasError) {
                const submitBtn = form.querySelector("button[type='submit']");
                if (submitBtn) {
                    submitBtn.disabled = true;
                    submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Đang xử lý...';
                }
            }
        });
    }
});
