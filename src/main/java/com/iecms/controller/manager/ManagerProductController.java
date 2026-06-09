package com.iecms.controller.manager;

import com.iecms.entity.Color;
import com.iecms.entity.Product;
import com.iecms.entity.StorageZone;
import com.iecms.repository.ColorRepository;
import com.iecms.repository.ProductRepository;
import com.iecms.repository.StorageZoneRepository;
import com.iecms.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller("managerProductController")
@RequestMapping("/manager")
@RequiredArgsConstructor
public class ManagerProductController {

    private final ProductService productService;
    private final ProductRepository productRepository;
    private final ColorRepository colorRepository;
    private final StorageZoneRepository storageZoneRepository;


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
    @GetMapping("/products/create")
    public String showCreateForm(Model model) {

        // 1. Lấy toàn bộ sản phẩm để hiển thị vào dropdown "Sản phẩm liên kết"
        List<Product> products = productRepository.findAll();

        // 2. Lấy toàn bộ màu sắc (sắp xếp A→Z) để JS render danh sách gợi ý
        List<Color> colors = colorRepository.findAllByOrderByNameAsc();

        // 3. Lấy toàn bộ khu vực kho để hiển thị vào dropdown "Vị trí kệ kho"
        List<StorageZone> warehouseZones = storageZoneRepository.findAll();

        // 4. Đẩy dữ liệu vào Model để Thymeleaf render ra HTML
        model.addAttribute("products", products);
        model.addAttribute("colors", colors);
        model.addAttribute("warehouseZones", warehouseZones);

        // 5. Cờ editMode=false → form đang ở chế độ TẠO MỚI (không phải chỉnh sửa)
        model.addAttribute("editMode", false);
        model.addAttribute("skuId", null);
        model.addAttribute("selectedProductId", null);

        // 6. Thiết lập tiêu đề trang và điều hướng sidebar
        model.addAttribute("pageTitle", "Thêm mới Sản phẩm & Biến thể SKU");
        model.addAttribute("activePage", "manager-products-list");

        return "manager/manager_product_form";
    }
}