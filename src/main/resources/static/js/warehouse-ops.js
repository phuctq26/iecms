/* IECMS WMS - Staff PO Receiving Custom JS */

document.addEventListener("DOMContentLoaded", function () {
    const formIds = ["pickingForm", "receivingForm", "completeForm"];
    formIds.forEach(id => {
        const form = document.getElementById(id);
        if (form) {
            form.addEventListener("submit", function (event) {
                const submitBtn = form.querySelector("button[type='submit']");
                if (submitBtn) {
                    submitBtn.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Đang xử lý...';
                    setTimeout(() => {
                        submitBtn.disabled = true;
                    }, 0);
                }
            });
        }
    });

    // 2. Logic cho các trang in phiếu (Nhập kho / Xuất kho)
    const printContainer = document.querySelector('.print-container');
    if (printContainer) {
        initPrintReceipt();
    }
});

function initPrintReceipt() {
    let total = 0;

    const receiptDateEl = document.getElementById('receiptDate');
    if (receiptDateEl && receiptDateEl.dataset.rawDate) {
        const raw = receiptDateEl.dataset.rawDate.trim();
        const parts = raw.split(' ')[0].split('/');
        if (parts.length === 3) {
            receiptDateEl.innerText = `Ngày ${parts[0]} tháng ${parts[1]} năm ${parts[2]}`;
        }
    }

    // Tính toán thành tiền của từng dòng và cộng dồn tổng tiền
    document.querySelectorAll('.item-row').forEach(row => {
        // Hỗ trợ cả hai class của cột thực tế (qty-actual-cell hoặc td thứ 6)
        const qtyCell = row.querySelector('.qty-actual-cell') || row.querySelector('td:nth-child(6)');
        const qty = parseInt(qtyCell.innerText.replace(/,/g, '')) || 0;

        const priceCell = row.querySelector('.price-cell');
        const price = parseFloat(priceCell.getAttribute('data-price')) || 0;

        const amount = qty * price;
        total += amount;

        // Điền thành tiền cho dòng hiện tại
        const amountCell = row.querySelector('.amount-cell');
        if (amountCell) {
            amountCell.innerText = amount.toLocaleString('vi-VN');
        }
    });

    // Điền tổng tiền số
    const totalAmountElem = document.getElementById('totalAmount');
    if (totalAmountElem) {
        totalAmountElem.innerText = total.toLocaleString('vi-VN');
    }

    // Điền tổng tiền chữ
    const totalTextElem = document.getElementById('totalText');
    if (totalTextElem) {
        totalTextElem.innerText = DocTienBangChu(total);
    }

    // Tự động mở hộp thoại in và tự động đóng tab sau khi in/hủy
    setTimeout(function() {
        window.print();
        window.close();
    }, 300);
}

// Thuật toán đọc số tiền thành chữ
const mangSo = ['không', 'một', 'hai', 'ba', 'bốn', 'năm', 'sáu', 'bảy', 'tám', 'chín'];

function docBlock(so, isFirstBlock) {
    let tram = Math.floor(so / 100);
    let chuc = Math.floor((so % 100) / 10);
    let donvi = so % 10;
    let chuoi = "";

    if (tram > 0) {
        chuoi += mangSo[tram] + " trăm";
    } else if (!isFirstBlock) {
        chuoi += "không trăm";
    }

    if (chuc > 1) {
        chuoi += " " + mangSo[chuc] + " mươi";
    } else if (chuc === 1) {
        chuoi += " mười";
    } else if (chuc === 0 && donvi > 0 && !isFirstBlock) {
        chuoi += " lẻ";
    } else if (chuc === 0 && donvi > 0 && isFirstBlock && tram > 0) {
        chuoi += " lẻ";
    }

    if (donvi === 1) {
        if (chuc > 1) {
            chuoi += " mốt";
        } else {
            chuoi += " một";
        }
    } else if (donvi === 5) {
        if (chuc > 0) {
            chuoi += " lăm";
        } else {
            chuoi += " năm";
        }
    } else if (donvi > 0) {
        chuoi += " " + mangSo[donvi];
    } else if (donvi === 0 && chuc === 0 && tram === 0 && isFirstBlock) {
        chuoi += " không";
    }

    return chuoi.trim();
}

function DocTienBangChu(soTien) {
    if (soTien === 0) return "Không đồng";
    if (soTien < 0) return "Âm " + DocTienBangChu(Math.abs(soTien));

    let str = Math.floor(soTien).toString();
    let blocks = [];
    while (str.length > 0) {
        let len = Math.min(3, str.length);
        blocks.unshift(parseInt(str.slice(-len)));
        str = str.slice(0, -len);
    }

    const donViTien = ["", "nghìn", "triệu", "tỷ", "nghìn tỷ", "triệu tỷ"];
    let result = "";

    for (let i = 0; i < blocks.length; i++) {
        let val = blocks[i];
        let hang = blocks.length - 1 - i;

        if (val > 0) {
            let isFirstBlock = (i === 0);
            result += " " + docBlock(val, isFirstBlock) + " " + donViTien[hang];
        }
    }

    result = result.replace(/\s+/g, ' ').trim();
    return result.charAt(0).toUpperCase() + result.slice(1) + " đồng";
}
