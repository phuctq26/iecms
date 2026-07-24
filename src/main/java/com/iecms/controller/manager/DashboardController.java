package com.iecms.controller.manager;

import com.iecms.entity.PurchaseOrder;
import com.iecms.repository.PORepository;
import com.iecms.repository.SkuRepository;
import com.iecms.repository.InventoryLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller("manager_dashboard")
@RequestMapping("/manager")
@RequiredArgsConstructor
public class DashboardController {

    private final SkuRepository skuRepository;
    private final PORepository poRepository;
    private final InventoryLogRepository inventoryLogRepository;
    private final com.iecms.repository.SORepository soRepository;

    @GetMapping("dashboard")
    public String showDashboard(Model model) {
        model.addAttribute("activePage", "manager-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Kho & Vận hành");

        // ==========================================
        // ==========================================
        long activeSkus = skuRepository.countByIsActiveTrue();
        long lowStockSkus = skuRepository.countLowStockSkus();
        long pendingPOs = poRepository.countByStatus(PurchaseOrder.PoStatus.PENDING);
        long pendingSOs = soRepository.countByStatus(com.iecms.entity.SalesOrder.SoStatus.PENDING);

        model.addAttribute("pendingSOs", pendingSOs);
        model.addAttribute("activeSkus", activeSkus);
        model.addAttribute("lowStockSkus", lowStockSkus);
        model.addAttribute("pendingOrders", pendingPOs);

        // ==========================================
        // 2. DỮ LIỆU CHO BIỂU ĐỒ 6 THÁNG
        // ==========================================
        java.time.LocalDate now = java.time.LocalDate.now();
        java.time.LocalDateTime startDate = now.minusMonths(5).withDayOfMonth(1).atStartOfDay();

        java.util.List<Object[]> rawData = inventoryLogRepository.getMonthlyImportExportData(startDate);

        java.util.List<String> labels = new java.util.ArrayList<>();
        java.util.List<Long> importData = new java.util.ArrayList<>();
        java.util.List<Long> exportData = new java.util.ArrayList<>();

        java.util.Map<String, Long[]> dataMap = new java.util.LinkedHashMap<>();
        for (int i = 5; i >= 0; i--) {
            java.time.LocalDate monthDate = now.minusMonths(i);
            String key = monthDate.getMonthValue() + "/" + monthDate.getYear();
            dataMap.put(key, new Long[]{0L, 0L});
            labels.add("Tháng " + monthDate.getMonthValue());
        }

        for (Object[] row : rawData) {
            int m = ((Number) row[0]).intValue();
            int y = ((Number) row[1]).intValue();
            String changeType = (String) row[2];
            long qty = ((Number) row[3]).longValue();

            String key = m + "/" + y;
            if (dataMap.containsKey(key)) {
                Long[] qtyArr = dataMap.get(key);
                if ("INCREASE".equals(changeType)) {
                    qtyArr[0] += qty; // Cộng dồn Nhập kho
                } else if ("DECREASE".equals(changeType)) {
                    qtyArr[1] += qty; // Cộng dồn Xuất kho
                }
            }
        }

        for (Long[] qtyArr : dataMap.values()) {
            importData.add(qtyArr[0]);
            exportData.add(qtyArr[1]);
        }

        // Format lists to JSON array strings
        String labelsJson = "[" + labels.stream().map(l -> "\"" + l + "\"").collect(java.util.stream.Collectors.joining(",")) + "]";
        String importJson = importData.toString();
        String exportJson = exportData.toString();

        model.addAttribute("chartLabels", labelsJson);
        model.addAttribute("chartImportData", importJson);
        model.addAttribute("chartExportData", exportJson);

        // Lấy TẤT CẢ các sản phẩm đã HẾT HÀNG (Tồn kho = 0)
        java.util.List<com.iecms.entity.Sku> outOfStockSkus = skuRepository
                .findAllWithRelations().stream()
                .filter(s -> s.getStockQuantity() == 0)
                .collect(java.util.stream.Collectors.toList());

        // Vẫn gán vào biến "top5LowStock" để HTML cũ không bị lỗi
        model.addAttribute("top5LowStock", outOfStockSkus);

//        java.util.Set<String> pendingSkuCodes = new java.util.HashSet<>();
//        for (String url : pendingUrls) {
//            if (url != null && url.contains("skuCode=")) {
//                pendingSkuCodes.add(url.substring(url.indexOf("skuCode=") + 8));
//            }
//        }
//        model.addAttribute("pendingSkuCodes", pendingSkuCodes);

        return "manager/manager_dashboard";
    }
}