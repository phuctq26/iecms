document.addEventListener("DOMContentLoaded", function () {
    const configEl = document.getElementById('dashboardConfig');
    if (configEl) {
        try {
            window.dashboardData = {
                importData: JSON.parse(configEl.getAttribute('data-import') || '[]'),
                exportData: JSON.parse(configEl.getAttribute('data-export') || '[]'),
                labelsData: JSON.parse(configEl.getAttribute('data-labels') || '[]')
            };
        } catch (e) {
            console.error("Parse dashboardConfig error:", e);
        }
    }

    if (!window.dashboardData) return;

    const importData = window.dashboardData.importData || [];
    const exportData = window.dashboardData.exportData || [];
    const labelsData = window.dashboardData.labelsData || [];

    // 2. Thuật toán tìm giá trị lớn nhất để đồng bộ trục Y
    const maxImport = importData.length > 0 ? Math.max(...importData) : 0;
    const maxExport = exportData.length > 0 ? Math.max(...exportData) : 0;
    const absoluteMax = Math.max(maxImport, maxExport);
    const yAxisMax = absoluteMax > 0 ? absoluteMax : 10;

    // 3. Cấu hình chung cho biểu đồ
    const commonOptions = {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
            legend: { display: false },
            tooltip: {
                padding: 12,
                backgroundColor: '#0F1A2C',
                titleFont: { family: "'Inter', sans-serif", size: 12, weight: '600' },
                bodyFont: { family: "'Inter', sans-serif", size: 12 },
                callbacks: {
                    label: function (context) {
                        return new Intl.NumberFormat('vi-VN').format(context.parsed.y) + ' đơn vị';
                    }
                }
            }
        },
        scales: {
            x: { grid: { display: false }, ticks: { font: { family: "'Inter', sans-serif", size: 11 }, color: '#64748B' } },
            y: { suggestedMax: yAxisMax, border: { dash: [4, 4] }, grid: { color: '#E2E8F0' }, ticks: { font: { family: "'Inter', sans-serif", size: 11 }, color: '#64748B', callback: function (value) { return value >= 1000 ? (value / 1000) + 'k' : value; } } }
        }
    };

    // 4. Lệnh vẽ Biểu đồ
    const importCtx = document.getElementById('importChart');
    if (importCtx) {
        new Chart(importCtx.getContext('2d'), { type: 'bar', data: { labels: labelsData, datasets: [{ label: 'Nhập kho', data: importData, backgroundColor: '#0066B3', borderRadius: 6, barPercentage: 0.6, categoryPercentage: 0.6 }] }, options: commonOptions });
    }

    const exportCtx = document.getElementById('exportChart');
    if (exportCtx) {
        new Chart(exportCtx.getContext('2d'), { type: 'bar', data: { labels: labelsData, datasets: [{ label: 'Xuất kho', data: exportData, backgroundColor: '#38BDF8', borderRadius: 6, barPercentage: 0.6, categoryPercentage: 0.6 }] }, options: commonOptions });
    }

    // ==========================================
    // THUẬT TOÁN PHÂN TRANG BẢNG SẢN PHẨM HẾT HÀNG
    // ==========================================
    const rowsPerPage = 5; // Số dòng hiển thị trên mỗi trang
    const tableBody = document.getElementById('lowStockBody');

    if (tableBody) {
        const rows = tableBody.querySelectorAll('.low-stock-row');
        const paginationUl = document.getElementById('low-stock-pagination');
        let currentPage = 1;

        // Hàm hiển thị dòng theo trang
        function displayRows(page) {
            const start = (page - 1) * rowsPerPage;
            const end = start + rowsPerPage;

            rows.forEach((row, index) => {
                if (index >= start && index < end) {
                    row.style.display = ''; // Hiện
                } else {
                    row.style.display = 'none'; // Ẩn
                }
            });
        }

        // Hàm vẽ nút chuyển trang
        // Hàm vẽ nút chuyển trang (Bao gồm cả nút < và >)
        function setupPagination() {
            const pageCount = Math.ceil(rows.length / rowsPerPage);
            paginationUl.innerHTML = '';

            if (pageCount <= 1) return; // Không hiện số trang nếu chỉ có 1 trang

            const prevLi = document.createElement('li');
            prevLi.className = `page-item ${currentPage === 1 ? 'disabled' : ''}`;
            prevLi.style.cursor = currentPage === 1 ? 'not-allowed' : 'pointer';
            prevLi.innerHTML = `<a class="page-link">&laquo;</a>`;
            prevLi.addEventListener('click', function() {
                if (currentPage > 1) {
                    currentPage--;
                    displayRows(currentPage);
                    setupPagination();
                }
            });
            paginationUl.appendChild(prevLi);

            for (let i = 1; i <= pageCount; i++) {
                const li = document.createElement('li');
                li.className = `page-item ${i === currentPage ? 'active' : ''}`;
                li.style.cursor = 'pointer';

                const a = document.createElement('a');
                a.className = 'page-link';
                a.textContent = i;

                li.appendChild(a);

                li.addEventListener('click', function() {
                    currentPage = i;
                    displayRows(currentPage);
                    setupPagination(); // Vẽ lại thanh phân trang
                });

                paginationUl.appendChild(li);
            }

            const nextLi = document.createElement('li');
            nextLi.className = `page-item ${currentPage === pageCount ? 'disabled' : ''}`; // Nếu ở trang cuối thì làm mờ nút
            nextLi.style.cursor = currentPage === pageCount ? 'not-allowed' : 'pointer';
            nextLi.innerHTML = `<a class="page-link">&raquo;</a>`;
            nextLi.addEventListener('click', function() {
                if (currentPage < pageCount) {
                    currentPage++;
                    displayRows(currentPage);
                    setupPagination(); // Vẽ lại thanh phân trang
                }
            });
            paginationUl.appendChild(nextLi);
        }
        // Khởi chạy
        if (rows.length > 0) {
            displayRows(1);
            setupPagination();
        }
    }
});