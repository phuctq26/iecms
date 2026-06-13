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
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String status,
            Model model) {

        // 1. Lọc dữ liệu từ Database
        List<Supplier> suppliers = supplierRepository.searchSuppliers(query, status);

        // 2. Trả danh sách và các giá trị tìm kiếm về lại màn hình
        model.addAttribute("suppliers", suppliers);
        model.addAttribute("activePage", "manager-suppliers");
        model.addAttribute("pageTitle", "Danh mục Nhà cung cấp");
        model.addAttribute("searchQuery", query);
        model.addAttribute("typeFilter", type);
        model.addAttribute("statusFilter", status);

        return "manager/manager_suppliers";
    }

    @org.springframework.web.bind.annotation.PostMapping("/suppliers/toggle-status/{id}")
    public String toggleSupplierStatus(
            @org.springframework.web.bind.annotation.PathVariable("id") Integer id,
            jakarta.servlet.http.HttpServletRequest request) {

        // Tìm nhà cung cấp trong DB
        Supplier supplier = supplierRepository.findById(id).orElse(null);
        if (supplier != null) {
            // Đảo ngược trạng thái hiện tại (Đang bật -> Tắt, Đang tắt -> Bật)
            supplier.setActive(!supplier.isActive());
            supplierRepository.save(supplier);
        }

        // Lấy lại đường dẫn hiện tại (để giữ nguyên trạng thái tìm kiếm nếu có)
        String referer = request.getHeader("Referer");
        return "redirect:" + (referer != null ? referer : "/manager/suppliers");
    }
}