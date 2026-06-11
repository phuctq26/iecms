package com.iecms.controller.manager;

import com.iecms.entity.PurchaseOrder;
import com.iecms.repository.PORepository;
import com.iecms.repository.SkuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller("manager_dashboard")
@RequestMapping("/manager")
@RequiredArgsConstructor
public class DashboardController {

    // Inject Repository vào
    private final SkuRepository skuRepository;
    private final PORepository poRepository;

    @GetMapping("dashboard")
    public String showDashboard(Model model) {
        model.addAttribute("activePage", "manager-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Kho & Vận hành");

        // 1. Lấy dữ liệu thật từ DB
        long activeSkus = skuRepository.countByIsActiveTrue();
        long lowStockSkus = skuRepository.countLowStockSkus();
        long pendingPOs = poRepository.countByStatus(PurchaseOrder.PoStatus.PENDING);
        // Tỷ lệ kiểm kê (Tạm thời fix cứng hoặc bạn có thể query thêm nếu có tính năng Audit)
        double inventoryAccuracy = 99.4;

        // 2. Gắn biến vào giao diện
        model.addAttribute("activeSkus", activeSkus);
        model.addAttribute("lowStockSkus", lowStockSkus);
        model.addAttribute("pendingOrders", pendingPOs);
        model.addAttribute("inventoryAccuracy", inventoryAccuracy);

        return "manager/manager_dashboard";
    }
}