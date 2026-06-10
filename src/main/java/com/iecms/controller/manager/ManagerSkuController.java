package com.iecms.controller.manager;

import com.iecms.dto.*;
import com.iecms.entity.*;
import com.iecms.repository.*;
import com.iecms.service.CloudinaryService;
import com.iecms.service.ProductService;
import com.iecms.service.SkuService;
import jakarta.persistence.EntityNotFoundException;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/manager/skus")
@RequiredArgsConstructor
public class ManagerSkuController {

    private static final int PAGE_SIZE = 10;
    private final SkuService skuService;
    private final StorageZoneRepository storageZoneRepository;
    private final ProductRepository productRepository;
    private final ColorRepository colorRepository;
    private final SkuRepository skuRepository;
    private final SizeRepository sizeRepository;
    private final CloudinaryService cloudinaryService;
    private final CategoryRepository categoryRepository;
    private final ProductService productService;

    // ──────────────────────────────────────────────
    // Danh sách SKU
    // GET /manager/skus
    // ──────────────────────────────────────────────
    @GetMapping
    public String listSkus(@RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(required = false) Integer zone,
            @RequestParam(required = false, defaultValue = "") String stockStatus,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        // Phân trang mặc định theo mã SKU tăng dần
        PageRequest pageable = PageRequest.of(page, PAGE_SIZE, Sort.by("code").ascending());
        // Lấy danh sách DTO đã được lọc
        Page<SkuListDTO> skuPage = skuService.findSkusFiltered(query, zone, stockStatus, pageable);
        // Lấy danh sách Zone cung cấp cho bộ lọc chọn vùng
        List<StorageZone> zones = storageZoneRepository.findAll();
        // Nạp tất cả vào Model để truyền xuống giao diện
        model.addAttribute("skuPage", skuPage);
        model.addAttribute("zones", zones);
        model.addAttribute("query", query);
        model.addAttribute("selectedZone", zone);
        model.addAttribute("selectedStockStatus", stockStatus);
        model.addAttribute("activePage", "manager-skus-list");
        model.addAttribute("pageTitle", "Quản lý Biến thể SKU");
        return "manager/sku-list";
    }

    // ──────────────────────────────────────────────
    // Chi tiết SKU
    // GET /manager/skus/{id}
    // ──────────────────────────────────────────────
    @GetMapping("/{id}")
    public String skuDetail(@PathVariable int id, Model model) {
        try {
            // 1. Gọi Service lấy DTO
            SkuDetailDTO sku = skuService.getSkuDetail(id);

            // 2. Truyền DTO sang giao diện Thymeleaf
            model.addAttribute("sku", sku);

            // 3. Thiết lập thông số điều hướng sidebar và tiêu đề
            model.addAttribute("activePage", "manager-skus-list");
            model.addAttribute("pageTitle", "Chi tiết SKU — " + sku.getCode());

            return "manager/sku-detail";
        } catch (EntityNotFoundException e) {
            // Nếu không có ID tương ứng, tự động redirect về trang danh sách
            return "redirect:/manager/skus";
        }
    }

    @PostMapping("/{id}/toggle-status")
    public String toggleSkuStatus(@PathVariable("id") int id, RedirectAttributes redirectAttrs) {
        Sku sku = skuRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy SKU với ID: " + id));
        sku.setActive(!sku.isActive());
        skuRepository.save(sku);

        redirectAttrs.addFlashAttribute("successMessage",
                "Đã " + (sku.isActive() ? "kích hoạt" : "tạm khóa") + " biến thể SKU " + sku.getCode()
                        + " thành công!");
        return "redirect:/manager/skus";
    }

    private void loadFormData(Model model) {
        model.addAttribute("categories", categoryRepository.findAllByOrderByNameAsc());
        model.addAttribute("colors", colorRepository.findAllByOrderByNameAsc());
        model.addAttribute("sizes", sizeRepository.findAll());
        model.addAttribute("warehouseZones", storageZoneRepository.findAll());
        model.addAttribute("nextProductCode", productService.getNextProductCode());
        model.addAttribute("editMode", false);
        model.addAttribute("pageTitle", "Thêm mới Sản phẩm & Biến thể SKU");
        model.addAttribute("activePage", "manager-products-list");
    }

    @GetMapping("/create")
    public String showCreateForm(Model model) {
        loadFormData(model);
        ProductCreateForm form = new ProductCreateForm();
        List<StorageZone> zones = storageZoneRepository.findAll();
        if (zones != null && !zones.isEmpty()) {
            form.setDefaultZone(zones.get(0).getCode());
        }
        model.addAttribute("productCreateForm", form);
        return "manager/manager_sku_form";
    }
    @PostMapping("/products/create")
    public String createProduct(
            @ModelAttribute @Valid ProductCreateForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttrs,
            Model model) {
        // Kiểm tra trùng tên sản phẩm (Gắn lỗi trực tiếp vào trường productName)
        if (productService.existsByName(form.getProductName())) {
            bindingResult.rejectValue("productName", "error.productName",
                    "Tên sản phẩm này đã tồn tại. Vui lòng chọn tên khác!");
        }

        // Nếu có bất kỳ lỗi nào (kể cả lỗi trùng tên ở trên)
        if (bindingResult.hasErrors()) {
            loadFormData(model); // BẮT BUỘC: Nạp lại dữ liệu dropdown
            return "manager/manager_product_form"; // Trả thẳng về view, không redirect
        }

        if (bindingResult.hasErrors()) {
            StringBuilder sb = new StringBuilder("Lỗi định dạng dữ liệu: ");
            bindingResult.getFieldErrors().forEach(err -> {
                sb.append("[").append(err.getField()).append("] ").append(err.getDefaultMessage()).append("; ");
            });
            redirectAttrs.addFlashAttribute("errorMessage", sb.toString());
            return "redirect:/manager/products/create";
        }

        // 1. Tải ảnh sản phẩm lên Cloudinary nếu có
        String productImageUrl = null;
        if (form.getImageFile() != null && !form.getImageFile().isEmpty()) {
            try {
                productImageUrl = cloudinaryService.uploadFile(form.getImageFile(), "products");
            } catch (Exception e) {
                redirectAttrs.addFlashAttribute("errorMessage",
                        "Lỗi khi tải ảnh sản phẩm lên Cloudinary: " + e.getMessage());
                return "redirect:/manager/products/create";
            }
        }

        // 2. Tìm Category từ DB (dựa trên ID người dùng chọn ở form)
        Category category = categoryRepository.findById(form.getCategoryId())
                .orElseThrow(
                        () -> new IllegalArgumentException("Không tìm thấy danh mục với ID: " + form.getCategoryId()));

        String nextProductCode = productService.getNextProductCode();

        // 3. Build thực thể Product với mã đã sinh
        Product product = Product.builder()
                .code(nextProductCode)
                .name(form.getProductName())
                .category(category)
                .description(form.getDescription())
                .imageUrl(productImageUrl)
                .isActive(form.isActive())
                .build();

        // 4. Lưu Product vào DB trước để lấy ID tự sinh
        productService.save(product);

        // 5. Lặp qua danh sách SKU gửi lên từ bảng biến thể để lưu từng biến thể
        if (form.getSkus() != null) {
            int skuIndex = 1;
            for (SkuSubForm subForm : form.getSkus()) {
                // Lấy các thực thể Color, Size, StorageZone tương ứng từ cơ sở dữ liệu
                Color color = colorRepository.findById(subForm.getColorId()).orElse(null);
                Size size = sizeRepository.findById(subForm.getSizeId()).orElse(null);
                if (color == null || size == null) {
                    redirectAttrs.addFlashAttribute("errorMessage",
                            "Màu sắc hoặc Kích cỡ được chọn cho SKU không hợp lệ hoặc đã bị xoá!");
                    return "redirect:/manager/products/create";
                }

                // (Tôi đã viết sẵn phương thức findByCode(code) này vào StorageZoneRepository
                // giúp bạn rồi)
                StorageZone zone = storageZoneRepository.findByCode(subForm.getZoneCode()).orElse(null);

                // Tải ảnh SKU lên Cloudinary nếu có
                String skuImageUrl = null;
                if (subForm.getImageFile() != null && !subForm.getImageFile().isEmpty()) {
                    try {
                        skuImageUrl = cloudinaryService.uploadFile(subForm.getImageFile(), "skus");
                    } catch (Exception e) {
                        redirectAttrs.addFlashAttribute("errorMessage",
                                "Lỗi khi tải ảnh biến thể SKU lên Cloudinary: " + e.getMessage());
                        return "redirect:/manager/products/create";
                    }
                }

                String generatedSkuCode = product.getCode() + "-SKU" + String.format("%03d", skuIndex++);

                // Build thực thể Sku và liên kết với Product vừa tạo
                Sku sku = Sku.builder()
                        .code(generatedSkuCode)
                        .product(product) // Liên kết khoá ngoại tới Product vừa lưu ở trên
                        .color(color)
                        .size(size)
                        .storageZone(zone)
                        .stockQuantity(subForm.getInitialStock() != null ? subForm.getInitialStock() : 0)
                        .minimumThreshold(subForm.getMinThreshold() != null ? subForm.getMinThreshold() : 10)
                        .imageUrl(skuImageUrl)
                        .isActive(true) // Mặc định trạng thái hoạt động là true
                        .build();

                // Lưu Sku xuống DB
                skuRepository.save(sku);
            }
        }

        // 5. Đẩy thông báo thành công và chuyển hướng (redirect) về lại danh sách sản
        // phẩm
        redirectAttrs.addFlashAttribute("successMessage", "Thêm mới sản phẩm và biến thể SKU thành công!");
        return "redirect:/manager/products";
    }
}
