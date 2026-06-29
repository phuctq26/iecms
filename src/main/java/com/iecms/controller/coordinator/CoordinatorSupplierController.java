package com.iecms.controller.coordinator;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/coordinator")
public class CoordinatorSupplierController {

    @GetMapping("/suppliers")
    public String showSuppliersPage(Model model) {
        // Đặt thuộc tính activePage giúp menu Sidebar sáng lên đúng vị trí "Danh mục Nhà cung cấp"
        model.addAttribute("activePage", "coordinator-po-suppliers");

        // Trỏ về đúng file giao diện coordinator_po_suppliers.html trong thư mục templates/coordinator/
        return "coordinator/coordinator_po_suppliers";
    }
}