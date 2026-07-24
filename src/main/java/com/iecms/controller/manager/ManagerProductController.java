package com.iecms.controller.manager;

import com.iecms.dto.ProductCreateForm;
import com.iecms.dto.SkuSubForm;
import com.iecms.entity.*;
import com.iecms.repository.*;
import com.iecms.repository.LocationRepository;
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

import java.util.*;

import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Controller("managerProductController")
@RequestMapping("/manager")
@RequiredArgsConstructor
public class ManagerProductController {

    private final ProductService productService;
    private final CategoryRepository categoryRepository;
    private final ColorRepository colorRepository;
    private final LocationRepository locationRepository;
    private final SizeRepository sizeRepository;
    private final SkuRepository skuRepository;
    private final CloudinaryService cloudinaryService;
    private final SkuService skuService;
    private final ProductRepository productRepository;
    private final BrandRepository brandRepository;
    private final SeasonRepository seasonRepository;

    @GetMapping("/products")
    public String productsPage(
            @RequestParam(value = "query", required = false) String query,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "seasonIds", required = false) List<Integer> seasonIds,
            @RequestParam(value = "brandId", required = false) Integer brandId,
            @RequestParam(value = "categoryId", required = false) Integer categoryId,
            @RequestParam(value = "startDate", required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate startDate,
            @RequestParam(value = "endDate", required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate endDate,
            @RequestParam(value = "minSkuCount", required = false) Integer minSkuCount,
            @RequestParam(value = "maxSkuCount", required = false) Integer maxSkuCount,
            @RequestParam(value = "hasImage", required = false) Boolean hasImage,
            @RequestParam(value = "page", defaultValue = "1") int page,
            Model model) {

        // Chuyển đổi status String từ ô Select sang kiểu Boolean
        Boolean isActive = null;
        if ("ACTIVE".equalsIgnoreCase(status))
            isActive = true;
        else if ("INACTIVE".equalsIgnoreCase(status))
            isActive = false;

        // Lấy danh sách sản phẩm (Mặc định 8 sản phẩm 1 trang)
        Page<Product> productPage = productService.getProducts(
                query,
                isActive,
                seasonIds,
                brandId,
                categoryId,
                startDate,
                endDate,
                minSkuCount,
                maxSkuCount,
                hasImage,
                page,
                8);

        // --- ĐẾM SKU VÀ TÍNH TỔNG TỒN KHO CHO MỖI SẢN PHẨM ---
        Map<Integer, Integer> skuCounts = new HashMap<>();
        Map<Integer, Long> productStockMap = new HashMap<>();
        for (Product product : productPage.getContent()) {
            skuCounts.put(product.getId(), skuRepository.countByProductId(product.getId()));
            productStockMap.put(product.getId(), skuRepository.sumStockQuantityByProductId(product.getId()));
        }
        model.addAttribute("skuCounts", skuCounts);
        model.addAttribute("productStockMap", productStockMap);

        // --- THỐNG KÊ CHO 4 THẺ KPI LỌC NHANH ---
        long totalProductsCount = productRepository.count();
        long activeProductsCount = productRepository.countByIsActiveTrue();
        long inactiveProductsCount = productRepository.countByIsActiveFalse();
        long noSkuProductsCount = productRepository.countProductsWithNoSku();

        model.addAttribute("totalProductsCount", totalProductsCount);
        model.addAttribute("activeProductsCount", activeProductsCount);
        model.addAttribute("inactiveProductsCount", inactiveProductsCount);
        model.addAttribute("noSkuProductsCount", noSkuProductsCount);

        // Kiểm tra xem người dùng có đang áp dụng bộ lọc nâng cao hay không
        boolean isAdvancedFilterOpen = (categoryId != null || brandId != null
                || (seasonIds != null && !seasonIds.isEmpty())
                || hasImage != null || startDate != null || endDate != null
                || minSkuCount != null || (maxSkuCount != null && maxSkuCount != 0));
        model.addAttribute("isAdvancedFilterOpen", isAdvancedFilterOpen);

        // Đẩy dữ liệu ra giao diện
        model.addAttribute("productPage", productPage);
        model.addAttribute("query", query);
        model.addAttribute("status", status);
        model.addAttribute("seasonIds", seasonIds);
        model.addAttribute("brandId", brandId);
        model.addAttribute("categoryId", categoryId);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("minSkuCount", minSkuCount);
        model.addAttribute("maxSkuCount", maxSkuCount);
        model.addAttribute("hasImage", hasImage);

        // Load reference lists for dropdown filters
        model.addAttribute("categories", categoryRepository.findAllByOrderByNameAsc());
        model.addAttribute("brands", brandRepository.findAllByOrderByNameAsc());
        model.addAttribute("seasons", seasonRepository.findAllByOrderByNameAsc());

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
        List<Location> zones = locationRepository.findByLevelTypeOrderByNameAsc(Location.LevelType.ZONE);
        List<Map<String, Object>> simpleZones = zones.stream().map(z -> {
            Map<String, Object> map = new HashMap<>();
            map.put("id", z.getId());
            map.put("name", z.getName());
            map.put("code", z.getCode());
            return map;
        }).collect(Collectors.toList());
        model.addAttribute("warehouseZones", simpleZones);

        model.addAttribute("brands", brandRepository.findAllByOrderByNameAsc());
        model.addAttribute("seasons", seasonRepository.findAllByOrderByNameAsc());
        model.addAttribute("nextProductCode", productService.getNextProductCode());
        model.addAttribute("editMode", false);
        model.addAttribute("pageTitle", "Thêm mới Sản phẩm & Biến thể SKU");
        model.addAttribute("activePage", "manager-products-list");
    }

    @GetMapping("/products/create")
    public String showCreateForm(Model model) {
        loadFormData(model);
        ProductCreateForm form = new ProductCreateForm();
        model.addAttribute("productCreateForm", form);
        return "manager/manager_product_form";
    }

    @PostMapping("/products/create")
    public String createProduct(
            @ModelAttribute @Valid ProductCreateForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttrs,
            Model model) {
        boolean isDuplicate = productRepository.existsByNameIgnoreCaseAndBrandIdAndSeasonId(
                cleanProductName(form.getProductName()),
                form.getBrand(),
                form.getSeason());
        if (isDuplicate) {
            bindingResult.rejectValue("productName", "error.product",
                    "Tên sản phẩm đã tồn tại trong tổ hợp Thương hiệu và Mùa này!");
        }

        if (bindingResult.hasErrors()) {
            loadFormData(model); // BẮT BUỘC: Nạp lại dữ liệu dropdown
            return "manager/manager_product_form"; // Trả thẳng về view, không redirect
        }

        // ============================================================
        // 1. TẢI ẢNH LÊN CLOUDINARY SONG SONG (PARALLEL UPLOADS)
        // ============================================================
        List<CompletableFuture<Void>> uploadFutures = new ArrayList<>();
        Map<Integer, String> skuImagesMap = new java.util.concurrent.ConcurrentHashMap<>();
        final String[] productImageUrlHolder = new String[1];
        // Tác vụ upload ảnh Product chính
        if (form.getImageFile() != null && !form.getImageFile().isEmpty()) {
            uploadFutures.add(CompletableFuture.runAsync(() -> {
                try {
                    productImageUrlHolder[0] = cloudinaryService.uploadFile(form.getImageFile(), "products");
                } catch (Exception e) {
                    throw new RuntimeException("Lỗi upload ảnh Product: " + e.getMessage());
                }
            }));
        }
        // Các tác vụ upload ảnh từng SKU biến thể
        if (form.getSkus() != null) {
            for (int i = 0; i < form.getSkus().size(); i++) {
                final int idx = i;
                SkuSubForm subForm = form.getSkus().get(i);
                if (subForm.getImageFile() != null && !subForm.getImageFile().isEmpty()) {
                    uploadFutures.add(CompletableFuture.runAsync(() -> {
                        try {
                            String url = cloudinaryService.uploadFile(subForm.getImageFile(), "skus");
                            skuImagesMap.put(idx, url);
                        } catch (Exception e) {
                            throw new RuntimeException(
                                    "Lỗi upload ảnh SKU tại dòng " + (idx + 1) + ": " + e.getMessage());
                        }
                    }));
                }
            }
        }
        // Đợi tất cả luồng upload song song hoàn thành
        if (!uploadFutures.isEmpty()) {
            try {
                CompletableFuture.allOf(uploadFutures.toArray(new CompletableFuture[0])).join();
            } catch (Exception e) {
                redirectAttrs.addFlashAttribute("errorMessage",
                        e.getCause() != null ? e.getCause().getMessage() : e.getMessage());
                return "redirect:/manager/products/create";
            }
        }
        String productImageUrl = productImageUrlHolder[0];

        // ============================================================
        // 2. TRUY VẤN DỮ LIỆU HÀNG LOẠT (BULK SELECT) TRÁNH N+1
        // ============================================================
        Category category = categoryRepository.findById(form.getCategoryId())
                .orElseThrow(
                        () -> new IllegalArgumentException("Không tìm thấy danh mục với ID: " + form.getCategoryId()));
        Map<Integer, Color> colorMap = new HashMap<>();
        Map<Integer, Size> sizeMap = new HashMap<>();
        Map<Integer, Location> locationMap = new HashMap<>();
        // Lấy các liên kết Brand, Season từ database
        Brand brand = brandRepository.findById(form.getBrand())
                .orElseThrow(
                        () -> new IllegalArgumentException("Không tìm thấy thương hiệu với ID: " + form.getBrand()));
        Season season = seasonRepository.findById(form.getSeason())
                .orElseThrow(
                        () -> new IllegalArgumentException("Không tìm thấy mùa ra mắt với ID: " + form.getSeason()));

        if (form.getSkus() != null && !form.getSkus().isEmpty()) {
            Set<Integer> colorIds = form.getSkus().stream().map(SkuSubForm::getColorId).filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            Set<Integer> sizeIds = form.getSkus().stream().map(SkuSubForm::getSizeId).filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            if (!colorIds.isEmpty()) {
                colorMap = colorRepository.findAllById(colorIds).stream()
                        .collect(Collectors.toMap(Color::getId, java.util.function.Function.identity()));
            }
            if (!sizeIds.isEmpty()) {
                sizeMap = sizeRepository.findAllById(sizeIds).stream()
                        .collect(Collectors.toMap(Size::getId, java.util.function.Function.identity()));
            }
            // Nạp Location theo ID (defaultLocationId hoặc locationId từng SKU)
            Set<Integer> locationIds = new java.util.HashSet<>();
            if (form.getDefaultLocationId() != null)
                locationIds.add(form.getDefaultLocationId());
            form.getSkus().stream()
                    .map(SkuSubForm::getLocationId).filter(Objects::nonNull)
                    .forEach(locationIds::add);
            if (!locationIds.isEmpty()) {
                locationMap = locationRepository.findAllById(locationIds).stream()
                        .collect(Collectors.toMap(Location::getId, java.util.function.Function.identity()));
            }
        }

        // ============================================================
        // 3. DỰNG THỰC THỂ PRODUCT & DANH SÁCH SKUS VÀ LƯU TRANSACTION
        // ============================================================
        String nextProductCode = productService.getNextProductCode();
        Product product = Product.builder()
                .code(nextProductCode)
                .name(cleanProductName(form.getProductName()))
                .category(category)
                .brand(brand)
                .season(season)
                .description(form.getDescription())
                .imageUrl(productImageUrl)
                .isActive(form.isActive())
                .build();
        List<Sku> skusToSave = new ArrayList<>();
        if (form.getSkus() != null) {
            int skuIndex = 1;
            for (int i = 0; i < form.getSkus().size(); i++) {
                SkuSubForm subForm = form.getSkus().get(i);
                Color color = colorMap.get(subForm.getColorId());
                Size size = sizeMap.get(subForm.getSizeId());
                if (color == null || size == null) {
                    redirectAttrs.addFlashAttribute("errorMessage",
                            "Màu sắc hoặc Kích cỡ được chọn cho SKU không hợp lệ!");
                    return "redirect:/manager/products/create";
                }
                Location location = subForm.getLocationId() != null
                        ? locationMap.get(subForm.getLocationId())
                        : (form.getDefaultLocationId() != null ? locationMap.get(form.getDefaultLocationId()) : null);
                Set<Location> locationSet = new java.util.HashSet<>();
                if (location != null)
                    locationSet.add(location);

                String skuImageUrl = skuImagesMap.get(i);
                String generatedSkuCode = nextProductCode + "-SKU" + String.format("%03d", skuIndex++);
                Sku sku = Sku.builder()
                        .code(generatedSkuCode)
                        .color(color)
                        .size(size)
                        .locations(locationSet)
                        .stockQuantity(0)
                        .minimumThreshold(subForm.getMinThreshold() != null ? subForm.getMinThreshold() : 10)
                        .imageUrl(skuImageUrl)
                        .isActive(true)
                        .build();
                skusToSave.add(sku);
            }
        }
        // Lưu Product và tất cả SKU trong 1 Transaction duy nhất
        productService.saveProductWithSkus(product, skusToSave);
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

        // Restore pre-filled data if there was a validation error from redirection
        if (model.asMap().containsKey("tempName")) {
            product.setName((String) model.asMap().get("tempName"));
        }
        if (model.asMap().containsKey("tempDescription")) {
            product.setDescription((String) model.asMap().get("tempDescription"));
        }
        if (model.asMap().containsKey("tempCategoryId")) {
            Integer catId = (Integer) model.asMap().get("tempCategoryId");
            if (catId != null) {
                categoryRepository.findById(catId).ifPresent(product::setCategory);
            }
        }
        if (model.asMap().containsKey("tempBrandId")) {
            Integer brandId = (Integer) model.asMap().get("tempBrandId");
            if (brandId != null) {
                brandRepository.findById(brandId).ifPresent(product::setBrand);
            }
        }
        if (model.asMap().containsKey("tempSeasonId")) {
            Integer seasonId = (Integer) model.asMap().get("tempSeasonId");
            if (seasonId != null) {
                seasonRepository.findById(seasonId).ifPresent(product::setSeason);
            }
        }

        model.addAttribute("product", product);
        model.addAttribute("categories", categoryRepository.findAllByOrderByNameAsc());
        model.addAttribute("brands", brandRepository.findAllByOrderByNameAsc());
        model.addAttribute("seasons", seasonRepository.findAllByOrderByNameAsc());
        return "manager/manager_product_update";
    }

    @PostMapping("/products/{id}/update")
    public String updateProduct(
            @PathVariable("id") Integer id,
            @RequestParam("productName") String productName,
            @RequestParam("categoryId") Integer categoryId,
            @RequestParam("brandId") Integer brandId,
            @RequestParam("seasonId") Integer seasonId,
            @RequestParam("description") String description,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            RedirectAttributes redirectAttrs) {

        // 1. Lấy sản phẩm gốc từ database ra
        Product product = productService.findById(id);
        if (product == null) {
            redirectAttrs.addFlashAttribute("errorMessage", "Không tìm thấy sản phẩm cần cập nhật!");
            return "redirect:/manager/products";
        }
        // Kiểm tra trùng lặp tổ hợp (Tên, Thương hiệu, Mùa)
        boolean isDuplicate = productRepository.existsByNameIgnoreCaseAndBrandIdAndSeasonIdAndIdNot(
                cleanProductName(productName),
                brandId,
                seasonId,
                id);
        if (isDuplicate) {
            redirectAttrs.addFlashAttribute("errorMessage",
                    "Tên sản phẩm đã tồn tại trong tổ hợp Thương hiệu và Mùa này!");
            redirectAttrs.addFlashAttribute("tempName", productName);
            redirectAttrs.addFlashAttribute("tempDescription", description);
            redirectAttrs.addFlashAttribute("tempCategoryId", categoryId);
            redirectAttrs.addFlashAttribute("tempBrandId", brandId);
            redirectAttrs.addFlashAttribute("tempSeasonId", seasonId);
            return "redirect:/manager/products/" + id + "/update";
        }

        // 2. Cập nhật các thông tin cơ bản
        product.setName(cleanProductName(productName));
        product.setDescription(description);

        Category category = categoryRepository.findById(categoryId).orElse(null);
        product.setCategory(category);

        Brand brand = brandRepository.findById(brandId).orElse(null);
        product.setBrand(brand);

        Season season = seasonRepository.findById(seasonId).orElse(null);
        product.setSeason(season);

        // 3. Xử lý logic tải ảnh lên Cloudinary
        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                // Tải ảnh mới lên và cập nhật URL
                String newImageUrl = cloudinaryService.uploadFile(imageFile, "products");
                product.setImageUrl(newImageUrl);
            } catch (Exception e) {
                redirectAttrs.addFlashAttribute("errorMessage", "Lỗi tải ảnh lên hệ thống: " + e.getMessage());
                redirectAttrs.addFlashAttribute("tempName", productName);
                redirectAttrs.addFlashAttribute("tempDescription", description);
                redirectAttrs.addFlashAttribute("tempCategoryId", categoryId);
                redirectAttrs.addFlashAttribute("tempBrandId", brandId);
                redirectAttrs.addFlashAttribute("tempSeasonId", seasonId);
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
        String trimmedName = name.trim();
        if (type.equalsIgnoreCase("LETTER") && !trimmedName.matches("^[A-Za-z]+$")) {
            return org.springframework.http.ResponseEntity.badRequest().body("Size chữ chỉ được phép chứa ký tự chữ!");
        }
        if (type.equalsIgnoreCase("NUMBER") && !trimmedName.matches("^\\d+$")) {
            return org.springframework.http.ResponseEntity.badRequest().body("Size số chỉ được phép chứa ký tự số!");
        }
        SizeType sizeType = SizeType.valueOf(type.toUpperCase());
        if (sizeRepository.existsByNameIgnoreCaseAndType(trimmedName, sizeType)) {
            return org.springframework.http.ResponseEntity.badRequest().body("Kích cỡ này đã tồn tại!");
        }
        Size newSize = Size.builder()
                .name(trimmedName)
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
            @RequestParam(value = "dis", required = false, defaultValue = "") String dis) {
        boolean exists = locationRepository.findByLevelTypeOrderByNameAsc(Location.LevelType.ZONE).stream()
                .anyMatch(c -> c.getName().equalsIgnoreCase(name.trim()));
        if (exists) {
            return org.springframework.http.ResponseEntity.badRequest().body("Khu vực này đã tồn tại!");
        }
        // Sinh mã code tự động: "ZONE-<NAME>"
        String code = "ZONE-" + name.trim().toUpperCase().replaceAll("\\s+", "-");
        Location newZone = Location.builder()
                .code(code)
                .name(name.trim())
                .levelType(Location.LevelType.ZONE)
                .parent(null)
                .build();
        Location saveZone = locationRepository.save(newZone);
        return org.springframework.http.ResponseEntity.ok(saveZone);
    }

    @PostMapping("/products/quick-create-brand")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> addBrand(
            @RequestParam("name") String name) {
        boolean exists = brandRepository.findAll().stream()
                .anyMatch(b -> b.getName().equalsIgnoreCase(name.trim()));
        if (exists) {
            return org.springframework.http.ResponseEntity.badRequest().body("Thương hiệu này đã tồn tại!");
        }
        Brand newBrand = Brand.builder()
                .name(name.trim())
                .build();
        Brand savedBrand = brandRepository.save(newBrand);
        return org.springframework.http.ResponseEntity.ok(savedBrand);
    }

    @PostMapping("/products/quick-create-season")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<?> addSeason(
            @RequestParam("name") String name) {
        boolean exists = seasonRepository.findAll().stream()
                .anyMatch(s -> s.getName().equalsIgnoreCase(name.trim()));
        if (exists) {
            return org.springframework.http.ResponseEntity.badRequest().body("Mùa vụ này đã tồn tại!");
        }
        Season newSeason = Season.builder()
                .name(name.trim())
                .build();
        Season savedSeason = seasonRepository.save(newSeason);
        return org.springframework.http.ResponseEntity.ok(savedSeason);
    }

    public static String cleanProductName(String name) {
        if (name == null)
            return "";
        String cleaned = name.replaceAll("[-_\\/]", " ");
        return cleaned.replaceAll("\\s+", " ").trim();
    }

    @GetMapping("/products/check-duplicate")
    @org.springframework.web.bind.annotation.ResponseBody
    public org.springframework.http.ResponseEntity<Boolean> checkDuplicate(
            @RequestParam("name") String name,
            @RequestParam("brandId") Integer brandId,
            @RequestParam("seasonId") Integer seasonId,
            @RequestParam(value = "excludeId", required = false) Integer excludeId) {

        String cleaned = cleanProductName(name);
        boolean isDuplicate;
        if (excludeId != null) {
            isDuplicate = productRepository.existsByNameIgnoreCaseAndBrandIdAndSeasonIdAndIdNot(
                    cleaned, brandId, seasonId, excludeId);
        } else {
            isDuplicate = productRepository.existsByNameIgnoreCaseAndBrandIdAndSeasonId(
                    cleaned, brandId, seasonId);
        }
        return org.springframework.http.ResponseEntity.ok(isDuplicate);
    }
}
