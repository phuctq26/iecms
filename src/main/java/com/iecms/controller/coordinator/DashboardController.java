package com.iecms.controller.coordinator;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.SalesOrder;
import com.iecms.repository.PORepository;
import com.iecms.repository.SORepository;
import com.iecms.repository.SalesOrderItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.math.BigDecimal;

@Controller("coordinator_dashboard")
@RequestMapping("/coordinator")
@RequiredArgsConstructor
public class DashboardController {

    private final PORepository poRepository;
    private final SORepository soRepository;
    private final SalesOrderItemRepository salesOrderItemRepository;

    @GetMapping("/dashboard")
    public String coordinatorPage(Model model) {
        model.addAttribute("activePage", "coordinator-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Điều phối");

        // 1. Đếm tổng
        long totalPo = poRepository.count();
        long totalSo = soRepository.count();
        long poCompletedToday = poRepository.countPoCompletedToday();
        long soCompletedToday = soRepository.countSoCompletedToday();

        // Đẩy dữ liệu ra HTML
        model.addAttribute("poCompletedToday", poCompletedToday); //số đơn nhập thành công trong ngày
        model.addAttribute("soCompletedToday", soCompletedToday); //số đơn xuất thành công trong ngày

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
        model.addAttribute("totalTransaction", formatCurrency(totalAmount)); // Định dạng tiền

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
}