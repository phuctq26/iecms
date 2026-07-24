package com.iecms.controller.coordinator;

import com.iecms.service.SupplierService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/coordinator")
@RequiredArgsConstructor // Tự động inject SupplierService (Lombok)
public class CoordinatorSupplierController {

    private final SupplierService supplierService;

    @GetMapping("/suppliers")
    public String showSuppliersPage(Model model) {
        model.addAttribute("activePage", "coordinator-po-suppliers");

        // Gọi service lấy danh sách NCC đang hoạt động kèm thống kê và truyền sang view
        model.addAttribute("suppliers", supplierService.getAllSupplierSummaries());

        return "coordinator/coordinator_po_suppliers";
    }
}