package com.iecms.controller.coordinator;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.SalesOrder;
import com.iecms.repository.PORepository;
import com.iecms.repository.SORepository;
import com.iecms.repository.SalesOrderItemRepository;
import com.iecms.repository.StorageZoneRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import java.security.Principal;
import org.springframework.data.domain.PageRequest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;

@Controller("coordinator_dashboard")
@RequestMapping("/coordinator")
@RequiredArgsConstructor
public class DashboardController {

    private final PORepository poRepository;
    private final SORepository soRepository;
    private final SalesOrderItemRepository salesOrderItemRepository;
    private final StorageZoneRepository storageZoneRepository;
    private final com.iecms.repository.SkuRepository skuRepository;

    @GetMapping("/dashboard")
    public String coordinatorPage(Model model, Principal principal) {
        model.addAttribute("activePage", "coordinator-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Điều phối");

        // 1. Đếm tổng
        long totalPo = poRepository.count();
        long totalSo = soRepository.count();
        long poCompletedToday = poRepository.countPoCompletedToday();
        long soCompletedToday = soRepository.countSoCompletedToday();

        // Đẩy dữ liệu ra HTML
        model.addAttribute("poCompletedToday", poCompletedToday);
        model.addAttribute("soCompletedToday", soCompletedToday);

        // 2. Đếm đơn lỗi
        long errorOrders = poRepository.countByStatus(PurchaseOrder.PoStatus.REJECTED)
                + soRepository.countByStatus(SalesOrder.SoStatus.EXCEPTION)
                + soRepository.countByStatus(SalesOrder.SoStatus.REJECTED);

        // 3. Tính tổng tiền giao dịch tháng này
        BigDecimal totalAmount = salesOrderItemRepository.calculateTotalTransactionThisMonth();
        if (totalAmount == null) {
            totalAmount = BigDecimal.ZERO;
        }

        model.addAttribute("poCount", totalPo);
        model.addAttribute("soCount", totalSo);
        model.addAttribute("errorCount", errorOrders);
        model.addAttribute("totalTransaction", formatCurrency(totalAmount));

        // 4. XỬ LÝ DANH SÁCH ĐƠN (Lấy tất cả)
        List<Map<String, Object>> recentOrders = new ArrayList<>();
        if (principal != null) {
            String email = principal.getName();
            // Đặt số lượng lớn (1000) để lấy toàn bộ đơn của user này thay vì chỉ 10 đơn
            org.springframework.data.domain.Pageable limit = PageRequest.of(0, 1000);

            for (Object[] row : poRepository.findRecentPOsByCreator(email, limit)) {
                recentOrders.add(mapOrderData(row, "PO"));
            }
            for (Object[] row : soRepository.findRecentSOsByCreator(email, limit)) {
                recentOrders.add(mapOrderData(row, "SO"));
            }

            // Sắp xếp gộp chung 2 loại theo th gian mới nhất
            recentOrders.sort((o1, o2) -> {
                java.time.LocalDateTime t1 = (java.time.LocalDateTime) o1.get("createdAt");
                java.time.LocalDateTime t2 = (java.time.LocalDateTime) o2.get("createdAt");
                return t2.compareTo(t1);
            });
        }
        model.addAttribute("recentOrders", recentOrders);

        // 5. TỒN KHO THEO KHU VỰC A, B, C
        List<Object[]> zoneStocks = storageZoneRepository.getZoneStockQuantities();
        long stockA = 0, stockB = 0, stockC = 0;

        for (Object[] row : zoneStocks) {
            String zoneName = (String) row[0];
            long currentStock = ((Number) row[1]).longValue();
            if (zoneName != null) {
                if (zoneName.toUpperCase().contains("A")) {
                    stockA += currentStock;
                } else if (zoneName.toUpperCase().contains("B")) {
                    stockB += currentStock;
                } else if (zoneName.toUpperCase().contains("C")) {
                    stockC += currentStock;
                }
            }
        }

        List<Map<String, Object>> zoneCapacities = new ArrayList<>();

        Map<String, Object> zoneA = new HashMap<>();
        zoneA.put("name", "Khu A (Thời trang Nam)");
        zoneA.put("stock", stockA);
        zoneCapacities.add(zoneA);

        Map<String, Object> zoneB = new HashMap<>();
        zoneB.put("name", "Khu B (Thời trang Nữ)");
        zoneB.put("stock", stockB);
        zoneCapacities.add(zoneB);

        Map<String, Object> zoneC = new HashMap<>();
        zoneC.put("name", "Khu C (Phụ kiện & Giày dép)");
        zoneC.put("stock", stockC);
        zoneCapacities.add(zoneC);

        model.addAttribute("zoneCapacities", zoneCapacities);

        // Lấy TOÀN BỘ danh sách SKU hết hoặc sắp hết hàng
        org.springframework.data.domain.Pageable lowStockLimit = PageRequest.of(0, 1000);
        model.addAttribute("lowStockSkus", skuRepository.findLowStockSkus(lowStockLimit));

        return "coordinator/coordinator_dashboard";
    }

    // Chuyển số to thành chữ "Tỷ", "Triệu"
    private String formatCurrency(BigDecimal amount) {
        if (amount.compareTo(new BigDecimal("1000000000")) >= 0) {
            return String.format("%.2f tỷ", amount.divide(new BigDecimal("1000000000")));
        } else if (amount.compareTo(new BigDecimal("1000000")) >= 0) {
            return String.format("%.2f triệu", amount.divide(new BigDecimal("1000000")));
        } else {
            return String.format("%,.0f đ", amount);
        }
    }

    // Hàm phụ trợ map dữ liệu
    private Map<String, Object> mapOrderData(Object[] row, String type) {
        Map<String, Object> order = new HashMap<>();
        order.put("code", row[0]);
        order.put("partner", row[1]);
        order.put("createdAt", row[2]);
        order.put("skuCount", row[4]);
        order.put("type", type);
        order.put("detailUrl", (type.equals("PO") ? "/coordinator/purchase-orders/detail?poCode=" : "/coordinator/sales-orders/detail?soCode=") + row[0]);

        String status = row[3].toString();
        String category = "all"; String badgeClass = ""; String statusText = "";

        if ("PENDING".equals(status)) {
            category = "pending"; badgeClass = "badge-pending"; statusText = "Chờ duyệt";
        } else if ("APPROVED".equals(status)) {
            category = "approved"; badgeClass = "badge-approved"; statusText = "Đã duyệt";
        } else if ("RECEIVING".equals(status) || "PICKING".equals(status) || "PICKED".equals(status) || "IN_PROGRESS".equals(status)) {
            category = "processing"; badgeClass = "badge-in-progress"; statusText = "Đang xử lý";
        } else if ("COMPLETED".equals(status)) {
            category = "completed"; badgeClass = "badge-completed"; statusText = "Hoàn thành";
        } else {
            category = "exception"; badgeClass = "badge-exception"; statusText = "Lỗi / Hủy";
        }

        order.put("category", category);
        order.put("badgeClass", badgeClass);
        order.put("statusText", statusText);
        return order;
    }
}