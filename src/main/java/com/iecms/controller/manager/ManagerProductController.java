package com.iecms.controller.manager;

import com.iecms.entity.Product;
import com.iecms.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller("managerProductController")
@RequestMapping("/manager")
@RequiredArgsConstructor
public class ManagerProductController {

    private final ProductService productService;

    @GetMapping("/products")
    public String productsPage(
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            Model model) {

        // Chuyển đổi status String từ ô Select sang kiểu Boolean
        Boolean isActive = null;
        if ("ACTIVE".equalsIgnoreCase(status)) isActive = true;
        else if ("INACTIVE".equalsIgnoreCase(status)) isActive = false;

        // Lấy danh sách sản phẩm (Mặc định 10 sản phẩm 1 trang)
        Page<Product> productPage = productService.getProducts(query, isActive, page, 10);

        // Đẩy dữ liệu ra giao diện
        model.addAttribute("productPage", productPage);
        model.addAttribute("query", query);
        model.addAttribute("status", status);
        model.addAttribute("activePage", "manager-products-list");
        model.addAttribute("pageTitle", "Danh sách Sản phẩm");

        return "manager/manager_products";
    }
}