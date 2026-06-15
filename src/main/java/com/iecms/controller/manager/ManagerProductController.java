package com.iecms.controller.manager;

import com.iecms.dto.ProductCreateForm;
import com.iecms.dto.SkuSubForm;
import com.iecms.entity.*;
import com.iecms.repository.*;
import com.iecms.service.CloudinaryService;
import com.iecms.service.ProductService;

import com.iecms.service.SkuService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

import java.util.HashMap;
import java.util.Map;

@Controller("managerProductController")
@RequestMapping("/manager")
@RequiredArgsConstructor
public class ManagerProductController {

    private final ProductService productService;
    private final CategoryRepository categoryRepository;
    private final ColorRepository colorRepository;
    private final StorageZoneRepository storageZoneRepository;
    private final SizeRepository sizeRepository;
    private final SkuRepository skuRepository;
    private final CloudinaryService cloudinaryService;
    private final SkuService skuService;
    private final ProductRepository productRepository;

    @GetMapping("/products")
    public String productsPage(
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "1") int page,
            Model model) {

        // Chuyển đổi status String từ ô Select sang kiểu Boolean
        Boolean isActive = null;
        if ("ACTIVE".equalsIgnoreCase(status))
            isActive = true;
        else if ("INACTIVE".equalsIgnoreCase(status))
            isActive = false;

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
    public String toggleProductStatus(@RequestParam("productId") Integer productId,
            RedirectAttributes redirectAttrs) {

        // 1. Lấy sản phẩm từ Database ra (giả định service của bạn có hàm findById)
        Product product = productService.findById(productId);
        List<Sku> skus = skuRepository.findByProductId(productId);

        if (product != null) {
            // 2. Đảo ngược trạng thái hiện tại: (đang true thì thành false, đang false thì
            // thành true)
            product.setActive(!product.isActive());
            for (Sku sku : skus) {
                sku.setActive(product.isActive());
                skuRepository.save(sku);
            }

            // 3. Lưu bản ghi mới xuống Database
            productRepository.save(product);
        }

        // 4. Redirect để load lại giao diện danh sách sản phẩm ngay lập tức
        redirectAttrs.addFlashAttribute("successMessage", "Cập nhật sản phẩm thành công!");
        return "redirect:/manager/products";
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

    @GetMapping("/products/check-name")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<Boolean> checkProductName(@RequestParam("name") String name) {
        boolean exists = productService.existsByName(name);
        return org.springframework.http.ResponseEntity.ok(exists);
    }

    @GetMapping("/products/create")
    public String showCreateForm(Model model) {
        loadFormData(model);
        ProductCreateForm form = new ProductCreateForm();
        List<StorageZone> zones = storageZoneRepository.findAll();
        if (zones != null && !zones.isEmpty()) {
            form.setDefaultZone(zones.get(0).getName());
        }
        model.addAttribute("productCreateForm", form);
        return "manager/manager_product_form";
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

        if (bindingResult.hasErrors()) {
            loadFormData(model); // BẮT BUỘC: Nạp lại dữ liệu dropdown
            return "manager/manager_product_form"; // Trả thẳng về view, không redirect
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
                StorageZone zone = storageZoneRepository.findByName(subForm.getZoneCode()).orElse(null);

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
                        .stockQuantity(0)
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

    @GetMapping("/products/{id}/detail")
    public String showProductDetail(@PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttrs) {
        Product product = productService.findById(id);
        if (product == null) {
            redirectAttrs.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm!");
            return "redirect:/manager/products";
        }
        model.addAttribute("product", product);
        return "manager/manager_product_detail";
    }

    @GetMapping("/products/{id}/update")
    public String showProductUpdate(@PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttrs) {
        Product product = productService.findById(id);
        if (product == null) {
            redirectAttrs.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm!");
            return "redirect:/manager/products";
        }
        model.addAttribute("product", product);
        model.addAttribute("categories", categoryRepository.findAllByOrderByNameAsc());
        return "manager/manager_product_update";
    }

    @PostMapping("/products/{id}/update")
    public String updateProduct(
            @PathVariable("id") Integer id,
            @RequestParam("productName") String productName,
            @RequestParam("categoryId") Integer categoryId,
            @RequestParam("description") String description,
            @RequestParam("imageFile") MultipartFile imageFile,
            RedirectAttributes redirectAttrs) {

        // 1. Lấy sản phẩm gốc từ database ra
        Product product = productService.findById(id);
        if (product == null) {
            redirectAttrs.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm cần cập nhật!");
            return "redirect:/manager/products";
        }

        // 2. Cập nhật các thông tin cơ bản
        product.setName(productName);
        product.setDescription(description);

        Category category = categoryRepository.findById(categoryId).orElse(null);
        product.setCategory(category);

        // 3. Xử lý logic tải ảnh lên Cloudinary
        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                // Tải ảnh mới lên và cập nhật URL
                String newImageUrl = cloudinaryService.uploadFile(imageFile, "products");
                product.setImageUrl(newImageUrl);
            } catch (Exception e) {
                redirectAttrs.addFlashAttribute("errorMessage", "Lỗi tải ảnh lên hệ thống: " + e.getMessage());
                return "redirect:/manager/products/" + id + "/update";
            }
        }

        // 4. Lưu lại sản phẩm đã cập nhật
        productService.save(product);

        // 5. Chuyển hướng về trang chi tiết
        redirectAttrs.addFlashAttribute("successMessage", "Cập nhật sản phẩm thành công!");
        return "redirect:/manager/products/" + id + "/detail";
    }

    @PostMapping("/products/quick-create-size")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> addSize(
            @RequestParam("name") String name,
            @RequestParam("type") String type) {
        SizeType sizeType = SizeType.valueOf(type.toUpperCase());
        if (sizeRepository.existsByNameIgnoreCaseAndType(name.trim(), sizeType)) {
            return org.springframework.http.ResponseEntity.badRequest().body("Kích cỡ này đã tồn tại!");
        }
        Size newSize = Size.builder()
                .name(name.trim())
                .type(sizeType)
                .build();

        Size savedSize = sizeRepository.save(newSize);
        // 5. Trả về đối tượng Size vừa lưu (kèm theo ID tự sinh để JS sử dụng)
        return org.springframework.http.ResponseEntity.ok(savedSize);
    }

    @PostMapping("/products/quick-create-color")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> addColor(
            @RequestParam("name") String name) {
        boolean exists = colorRepository.findAll().stream()
                .anyMatch(c -> c.getName().equalsIgnoreCase(name.trim()));
        if (exists) {
            return org.springframework.http.ResponseEntity.badRequest().body("Màu sắc này đã tồn tại!");
        }
        Color newColor = Color.builder()
                .name(name.trim())
                .build();
        Color savedColor = colorRepository.save(newColor);
        return org.springframework.http.ResponseEntity.ok(savedColor);
    }

    @PostMapping("/products/quick-create-category")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> addCategory(
            @RequestParam("name") String name) {
        boolean exists = categoryRepository.findAll().stream()
                .anyMatch(c -> c.getName().equalsIgnoreCase(name.trim()));
        if (exists) {
            return org.springframework.http.ResponseEntity.badRequest().body("Danh mục này đã tồn tại!");
        }
        Category newCategory = Category.builder()
                .name(name.trim())
                .build();
        Category saveCategory = categoryRepository.save(newCategory);
        return org.springframework.http.ResponseEntity.ok(saveCategory);
    }

    @PostMapping("/products/quick-create-zone")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> addZone(
            @RequestParam("name") String name,
            @RequestParam("dis") String dis) {
        boolean exists = storageZoneRepository.findAll().stream()
                .anyMatch(c -> c.getName().equalsIgnoreCase(name.trim()));
        if (exists) {
            return org.springframework.http.ResponseEntity.badRequest().body("Kệ kho này đã tồn tại!");
        }
        StorageZone newZone = StorageZone.builder()
                .name(name.trim())
                .description(dis.trim())
                .build();
        StorageZone saveZone = storageZoneRepository.save(newZone);
        return org.springframework.http.ResponseEntity.ok(saveZone);
    }
}
