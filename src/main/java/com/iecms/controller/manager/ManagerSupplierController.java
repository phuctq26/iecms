package com.iecms.controller.manager;

import com.iecms.entity.Supplier;
import com.iecms.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
@RequestMapping("/manager")
@RequiredArgsConstructor
public class ManagerSupplierController {

    private final SupplierRepository supplierRepository;

    @GetMapping("/suppliers")
    public String listSuppliers(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String status,
            Model model) {

        // Lấy danh sách từ CSDL
        //List<Supplier> suppliers = supplierRepository.searchSuppliers(query, status);

        // Đẩy dữ liệu sang HTML
        //model.addAttribute("suppliers", suppliers);
        model.addAttribute("activePage", "manager-suppliers");
        model.addAttribute("pageTitle", "Danh mục Nhà cung cấp");
        model.addAttribute("searchQuery", query);
        model.addAttribute("statusFilter", status);

        return "manager/manager_suppliers";
    }
}