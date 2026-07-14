document.addEventListener("DOMContentLoaded", function () {
    // 1. Lấy dữ liệu từ "Trạm trung chuyển" (được nhúng sẵn ở HTML)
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
});