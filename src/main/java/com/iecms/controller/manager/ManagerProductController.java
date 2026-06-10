package com.iecms.controller.manager;

import com.iecms.entity.Product;
import com.iecms.repository.SkuRepository;
import com.iecms.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.HashMap;
import java.util.Map;

@Controller("managerProductController")
@RequestMapping("/manager")
@RequiredArgsConstructor
public class ManagerProductController {

    private final ProductService productService;
    private final SkuRepository skuRepository;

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
        Page<Product> productPage = productService.getProducts(query, isActive, page, 8);

        // --- ĐẾM SKU ---
        Map<Integer, Integer> skuCounts = new HashMap<>();
        for (Product product : productPage.getContent()) {
            skuCounts.put(product.getId(), skuRepository.countByProductId(product.getId()));
        }
        model.addAttribute("skuCounts", skuCounts);

        // Đẩy dữ liệu ra giao diện
        model.addAttribute("productPage", productPage);
        model.addAttribute("query", query);
        model.addAttribute("status", status);
        model.addAttribute("activePage", "manager-products-list");
        model.addAttribute("pageTitle", "Danh sách Sản phẩm");

        return "manager/manager_products";
    }

    @PostMapping("/products/toggle-status")
    public String toggleProductStatus(@RequestParam("productId") Integer productId) {

        // 1. Lấy sản phẩm từ Database ra (giả định service của bạn có hàm findById)
        Product product = productService.findById(productId);

        if (product != null) {
            // 2. Đảo ngược trạng thái hiện tại: (đang true thì thành false, đang false thì thành true)
            product.setActive(!product.isActive());

            // 3. Lưu bản ghi mới xuống Database
            productService.save(product);
        }

        // 4. Redirect để load lại giao diện danh sách sản phẩm ngay lập tức
        return "redirect:/manager/products";
    }

    @GetMapping("/product-detail")   //manager_product_detail
    public String productDetailPage(@RequestParam("id") Integer id, Model model) {

        // 1. Dùng Service để tìm sản phẩm theo ID vừa được gửi lên từ nút bấm
        Product product = productService.findById(id);

        // 2. Nếu không tìm thấy thì tự động đẩy người dùng về lại trang danh sách
        if (product == null) {
            return "redirect:/manager/products";
        }

        // 3. Nếu tìm thấy, nhét dữ liệu sản phẩm vào Model để giao diện HTML dùng
        model.addAttribute("product", product);

        // Cập nhật tên thanh Header/Menu nếu cần
        model.addAttribute("activePage", "manager-products-list");
        model.addAttribute("pageTitle", "Chi tiết Sản phẩm");

        // 4. Trả về đúng tên file HTML giao diện chi tiết (tính từ thư mục templates)
        return "manager/manager_product_detail";
    }
}