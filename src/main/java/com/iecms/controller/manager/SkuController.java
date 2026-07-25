package com.iecms.controller.manager;

import com.iecms.dto.SkuCreateForm;
import com.iecms.dto.SkuDetailDTO;
import com.iecms.dto.SkuListDTO;
import com.iecms.dto.SkuSubForm;
import com.iecms.entity.*;
import com.iecms.repository.CategoryRepository;
import com.iecms.repository.ColorRepository;
import com.iecms.repository.LocationRepository;
import com.iecms.repository.ProductRepository;
import com.iecms.repository.SkuRepository;
import com.iecms.repository.SizeRepository;
import com.iecms.repository.BrandRepository;
import com.iecms.repository.SeasonRepository;
import com.iecms.service.CloudinaryService;
import com.iecms.service.SkuService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/manager/skus")
@RequiredArgsConstructor
public class SkuController {

    private static final int PAGE_SIZE = 10;
    private final SkuService skuService;
    private final LocationRepository locationRepository;
    private final ProductRepository productRepository;
    private final ColorRepository colorRepository;
    private final SkuRepository skuRepository;
    private final SizeRepository sizeRepository;
    private final CloudinaryService cloudinaryService;
    private final BrandRepository brandRepository;
    private final SeasonRepository seasonRepository;
    private final CategoryRepository categoryRepository;

    @GetMapping
    public String listSkus(
            @RequestParam(required = false, defaultValue = "") String query,
            @RequestParam(required = false) Integer zone,
            @RequestParam(required = false, defaultValue = "") String stockStatus,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Integer brand,
            @RequestParam(required = false) Integer season,
            @RequestParam(required = false) Integer category,
            @RequestParam(defaultValue = "0") String page,
            Model model) {

        int validatedPage = 0;
        try {
            validatedPage = Integer.parseInt(page.trim());
            if (validatedPage < 0) {
                validatedPage = 0;
            }
        } catch (NumberFormatException e) {
            validatedPage = 0;
        }
        PageRequest pageable = PageRequest.of(validatedPage, PAGE_SIZE, Sort.by("code").ascending());
        // Lấy danh sách DTO đã được lọc
        Page<SkuListDTO> skuPage = skuService.findSkusFiltered(query, zone, stockStatus, active, brand, season, category, pageable);
        List<Long> numOfSizeAndColor = skuService.countNumColorAndSize(query, zone, stockStatus, active, brand, season, category);

        // Lấy danh sách Zone (cấp ZONE) để cung cấp cho bộ lọc
        List<Location> zones = locationRepository.findByLevelTypeOrderByNameAsc(Location.LevelType.ZONE);

        // Lấy danh sách Brand và Season động từ Database
        List<Brand> brands = brandRepository.findAllByOrderByNameAsc();
        List<Season> seasons = seasonRepository.findAllByOrderByIdDesc();
        List<Category> categories = categoryRepository.findAllByOrderByNameAsc();

        // Nạp tất cả vào Model để truyền xuống giao diện
        model.addAttribute("skuPage", skuPage);
        model.addAttribute("sizeAndColor", numOfSizeAndColor);
        model.addAttribute("zones", zones);
        model.addAttribute("brands", brands);
        model.addAttribute("seasons", seasons);
        model.addAttribute("categories", categories);
        model.addAttribute("query", query);
        model.addAttribute("selectedZone", zone);
        model.addAttribute("selectedStockStatus", stockStatus);
        model.addAttribute("selectedActive", active);
        model.addAttribute("selectedBrand", brand);
        model.addAttribute("selectedSeason", season);
        model.addAttribute("selectedCategory", category);
        model.addAttribute("activePage", "manager-skus-list");
        model.addAttribute("pageTitle", "Quản lý Biến thể SKU");
        return "manager/sku-list";
    }

    @GetMapping("/{id}")
    public String skuDetail(@PathVariable int id,
                            @RequestParam(value = "startDate", required = false) String startDate,
                            @RequestParam(value = "endDate", required = false) String endDate,
                            Model model) {
        try {
            // 1. Gọi Service lấy DTO
            SkuDetailDTO sku = skuService.getSkuDetail(id, startDate, endDate);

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

    @GetMapping("/add")
    public String showAddSkuToProductForm(
            @RequestParam(value = "productId", required = false) Integer productId,
            Model model) {

        // 1. Nạp danh sách tất cả sản phẩm cho ô Dropdown chọn lựa ban đầu
        model.addAttribute("products", productRepository.findAll());

        // Nạp danh sách bổ trợ (màu sắc, kích cỡ, danh sách Zone, số lượng SKU của từng SP)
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

        // Tính chỉ số SKU cao nhất của từng sản phẩm để tự động sinh mã không trùng
        Map<Integer, Integer> skuCounts = new HashMap<>();
        List<Product> allProducts = productRepository.findAll();
        for (Product p : allProducts) {
            List<Sku> pSkus = skuRepository.findByProductId(p.getId());
            int maxIdx = 0;
            for (Sku s : pSkus) {
                if (s.getCode() != null) {
                    java.util.regex.Matcher m = java.util.regex.Pattern.compile("-SKU(\\d+)").matcher(s.getCode());
                    if (m.find()) {
                        try {
                            int idx = Integer.parseInt(m.group(1));
                            if (idx > maxIdx) maxIdx = idx;
                        } catch (Exception ignored) {}
                    }
                }
            }
            if (maxIdx < pSkus.size()) maxIdx = pSkus.size();
            skuCounts.put(p.getId(), maxIdx);
        }
        model.addAttribute("skuCounts", skuCounts);

        // 2. Khởi tạo đối tượng Form Binding của Thymeleaf
        SkuCreateForm form = new SkuCreateForm();

        // 3. Nếu người dùng đã chọn sản phẩm (có productId trên URL)
        List<Map<String, Object>> existingSkusDto = new ArrayList<>();
        if (productId != null) {
            Product product = productRepository.findById(productId).orElse(null);
            if (product != null) {
                model.addAttribute("selectedProduct", product);

                // Tìm và nạp các SKU hiện có của sản phẩm này
                List<Sku> dbSkus = skuRepository.findByProductId(productId);
                for (Sku sku : dbSkus) {
                    Map<String, Object> dto = new HashMap<>();
                    dto.put("id", sku.getId());
                    dto.put("code", sku.getCode());
                    dto.put("colorName", sku.getColor() != null ? sku.getColor().getName() : "");
                    dto.put("colorId", sku.getColor() != null ? sku.getColor().getId() : null);
                    dto.put("sizeName", sku.getSize() != null ? sku.getSize().getName() : "");
                    dto.put("sizeId", sku.getSize() != null ? sku.getSize().getId() : null);
                    dto.put("imageUrl", sku.getImageUrl());
                    dto.put("minimumThreshold", sku.getMinimumThreshold());

                    Location currentLoc = (sku.getLocations() != null && !sku.getLocations().isEmpty())
                            ? sku.getLocations().iterator().next()
                            : null;
                    List<Integer> pathIds = new ArrayList<>();
                    Location temp = currentLoc;
                    while (temp != null) {
                        pathIds.add(0, temp.getId());
                        temp = temp.getParent();
                    }
                    dto.put("locationPathIds", pathIds.toString()); // sinh ra chuỗi "[1, 2, 3]"
                    dto.put("locationId", currentLoc != null ? currentLoc.getId() : "");
                    existingSkusDto.add(dto);
                }

                // Set ID sản phẩm vào form để khi submit biết đang lưu cho sản phẩm nào
                form.setProductId(productId);
            }
        }
        model.addAttribute("existingSkus", existingSkusDto);

        model.addAttribute("skuCreateForm", form);
        model.addAttribute("pageTitle", "Thêm biến thể SKU vào sản phẩm");
        model.addAttribute("activePage", "manager-skus-list");

        return "manager/manager_sku_form"; // Tên file HTML mới của chúng ta
    }

    @PostMapping("/create")
    public String createSkus(@ModelAttribute SkuCreateForm form, RedirectAttributes redirectAttrs) {
        Product product = productRepository.findById(form.getProductId())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy sản phẩm"));
        // ============================================================
        // 1. PHÂN CHIA SKU MỚI VÀ SKU CŨ CẦN CẬP NHẬT
        // ============================================================
        List<SkuSubForm> newSkusForm = form.getSkus().stream()
                .filter(s -> s.getId() == null)
                .collect(Collectors.toList());

        List<SkuSubForm> existingSkusForm = form.getSkus().stream()
                .filter(s -> s.getId() != null)
                .collect(Collectors.toList());

        // ============================================================
        // 2. TẢI ẢNH LÊN CLOUDINARY SONG SONG (CẢ SKU MỚI VÀ CŨ NẾU CÓ UPLOAD)
        // ============================================================
        List<CompletableFuture<Void>> uploadFutures = new ArrayList<>();
        Map<Integer, String> skuImagesMap = new java.util.concurrent.ConcurrentHashMap<>();

        for (int i = 0; i < form.getSkus().size(); i++) {
            final int idx = i;
            SkuSubForm subForm = form.getSkus().get(i);
            if (subForm.getImageFile() != null && !subForm.getImageFile().isEmpty()) {
                uploadFutures.add(CompletableFuture.runAsync(() -> {
                    try {
                        String url = cloudinaryService.uploadFile(subForm.getImageFile(), "skus");
                        skuImagesMap.put(idx, url);
                    } catch (Exception e) {
                        throw new RuntimeException("Lỗi upload ảnh SKU tại dòng " + (idx + 1) + ": " + e.getMessage());
                    }
                }));
            }
        }

        if (!uploadFutures.isEmpty()) {
            try {
                CompletableFuture.allOf(uploadFutures.toArray(new CompletableFuture[0])).join();
            } catch (Exception e) {
                redirectAttrs.addFlashAttribute("errorMessage",
                        e.getCause() != null ? e.getCause().getMessage() : e.getMessage());
                return "redirect:/manager/skus/add?productId=" + form.getProductId();
            }
        }

        // ============================================================
        // 4. TRUY VẤN DỮ LIỆU LIÊN QUAN HÀNG LOẠT (BULK SELECT) TRÁNH N+1
        // ============================================================
        Set<Integer> colorIds = form.getSkus().stream().map(SkuSubForm::getColorId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Set<Integer> sizeIds = form.getSkus().stream().map(SkuSubForm::getSizeId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        // Lấy tập hợp các locationId từ form
        Set<Integer> locationIds = form.getSkus().stream().map(SkuSubForm::getLocationId)
                .filter(id -> id != null).collect(Collectors.toSet());

        Map<Integer, Color> colorMap = colorRepository.findAllById(colorIds).stream()
                .collect(Collectors.toMap(Color::getId, java.util.function.Function.identity()));

        Map<Integer, Size> sizeMap = sizeRepository.findAllById(sizeIds).stream()
                .collect(Collectors.toMap(Size::getId, java.util.function.Function.identity()));

        // Nạp các Location theo ID
        Map<Integer, Location> locationMap = locationRepository.findAllById(locationIds).stream()
                .collect(Collectors.toMap(Location::getId, java.util.function.Function.identity()));

        // Tải trước các SKU cũ cần cập nhật từ DB
        Set<Integer> existingSkuIds = existingSkusForm.stream()
                .map(SkuSubForm::getId)
                .collect(Collectors.toSet());
        Map<Integer, Sku> dbSkuMap = new HashMap<>();
        if (!existingSkuIds.isEmpty()) {
            dbSkuMap = skuRepository.findAllById(existingSkuIds).stream()
                    .collect(Collectors.toMap(Sku::getId, java.util.function.Function.identity()));
        }

        // ============================================================
        // 5. CẬP NHẬT SKU CŨ VÀ DỰNG DANH SÁCH SKU MỚI ĐỂ LƯU
        // ============================================================
        List<Sku> skusToInsert = new ArrayList<>();
        List<Sku> skusToUpdate = new ArrayList<>();

        for (int i = 0; i < form.getSkus().size(); i++) {
            SkuSubForm subForm = form.getSkus().get(i);
            Color color = colorMap.get(subForm.getColorId());
            Size size = sizeMap.get(subForm.getSizeId());

            if (color == null || size == null) {
                redirectAttrs.addFlashAttribute("errorMessage",
                        "Thông tin màu sắc hoặc kích cỡ của biến thể không hợp lệ!");
                return "redirect:/manager/skus/add?productId=" + form.getProductId();
            }

            Location location = subForm.getLocationId() != null ? locationMap.get(subForm.getLocationId()) : null;
            String skuImageUrl = skuImagesMap.get(i);

            if (subForm.getId() != null) {
                // Xử lý CẬP NHẬT SKU cũ
                Sku existingSku = dbSkuMap.get(subForm.getId());
                if (existingSku != null) {
                    // Cập nhật locations: xóa hết và thêm location mới
                    existingSku.getLocations().clear();
                    if (location != null) {
                        existingSku.getLocations().add(location);
                    }
                    existingSku.setMinimumThreshold(subForm.getMinThreshold() != null ? subForm.getMinThreshold() : 10);
                    if (skuImageUrl != null) {
                        existingSku.setImageUrl(skuImageUrl);
                    }
                    skusToUpdate.add(existingSku);
                }
            } else {
                // Xử lý THÊM MỚI SKU (tự động điều chỉnh mã nếu rỗng hoặc đã tồn tại)
                Set<Location> locationSet = new HashSet<>();
                if (location != null) locationSet.add(location);

                String skuCode = subForm.getCode();
                if (skuCode == null || skuCode.isBlank() || skuRepository.existsByCode(skuCode)) {
                    int nextIdx = 1;
                    List<Sku> pSkus = skuRepository.findByProductId(product.getId());
                    for (Sku s : pSkus) {
                        if (s.getCode() != null) {
                            java.util.regex.Matcher m = java.util.regex.Pattern.compile("-SKU(\\d+)").matcher(s.getCode());
                            if (m.find()) {
                                try {
                                    int idx = Integer.parseInt(m.group(1));
                                    if (idx >= nextIdx) nextIdx = idx + 1;
                                } catch (Exception ignored) {}
                            }
                        }
                    }
                    do {
                        skuCode = product.getCode() + "-SKU" + String.format("%03d", nextIdx++);
                    } while (skuRepository.existsByCode(skuCode));
                }

                Sku newSku = Sku.builder()
                        .code(skuCode)
                        .product(product)
                        .color(color)
                        .size(size)
                        .locations(locationSet)
                        .stockQuantity(0)
                        .minimumThreshold(subForm.getMinThreshold() != null ? subForm.getMinThreshold() : 10)
                        .imageUrl(skuImageUrl)
                        .isActive(true)
                        .build();
                skusToInsert.add(newSku);
            }
        }

        // Lưu cập nhật các SKU cũ
        if (!skusToUpdate.isEmpty()) {
            skuRepository.saveAll(skusToUpdate);
        }
        // Lưu các SKU mới
        if (!skusToInsert.isEmpty()) {
            skuService.saveAllSkus(skusToInsert);
        }

        redirectAttrs.addFlashAttribute("successMessage", "Lưu thông tin các biến thể SKU thành công!");
        return "redirect:/manager/skus";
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

    @GetMapping("/{id}/update")
    public String showSkuUpdate(@PathVariable("id") Integer id,
            Model model,
            RedirectAttributes redirectAttrs) {
        Sku sku = skuRepository.findByIdWithRelations(id).orElse(null);
        if (sku == null) {
            redirectAttrs.addFlashAttribute("errorMessage", "Không tìm thấy SKU!");
            return "redirect:/manager/skus";
        }

        Location currentLoc = (sku.getLocations() != null && !sku.getLocations().isEmpty())
                ? sku.getLocations().iterator().next()
                : null;

        List<Integer> pathIds = new ArrayList<>();
        Location temp = currentLoc;
        while (temp != null) {
            pathIds.add(0, temp.getId());
            temp = temp.getParent();
        }

        List<Location> zones = locationRepository.findByLevelTypeOrderByNameAsc(Location.LevelType.ZONE);
        List<Map<String, Object>> flatZones = new ArrayList<>();
        for (Location zone : zones) {
            Map<String, Object> map = new HashMap<>();
            map.put("id", zone.getId());
            map.put("name", zone.getName());
            map.put("code", zone.getCode());
            flatZones.add(map);
        }

        model.addAttribute("sku", sku);
        model.addAttribute("locationPathIds", pathIds.toString());
        model.addAttribute("warehouseZones", flatZones);
        model.addAttribute("activePage", "manager-skus-list");
        model.addAttribute("pageTitle", "Chỉnh sửa SKU — " + sku.getCode());
        return "manager/manager_sku_update";
    }

    /**
     * API: Lấy danh sách Location cấp ZONE (gốc) để khởi tạo phễu chọn vị trí trong form tạo SKU.
     */
    @GetMapping("/api/locations/zones")
    @ResponseBody
    public org.springframework.http.ResponseEntity<?> getZoneLocations() {
        List<Location> zones = locationRepository.findByLevelTypeOrderByNameAsc(Location.LevelType.ZONE);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Location loc : zones) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", loc.getId());
            item.put("name", loc.getName());
            item.put("code", loc.getCode());
            item.put("levelType", loc.getLevelType().name());
            item.put("hasChildren", locationRepository.existsByParentId(loc.getId()));
            result.add(item);
        }
        return org.springframework.http.ResponseEntity.ok(result);
    }

    /**
     * API: Lấy danh sách Location con trực tiếp theo parentId để dùng cho phễu chọn vị trí trong form tạo SKU.
     */
    @GetMapping("/api/locations/children")
    @ResponseBody
    public org.springframework.http.ResponseEntity<?> getChildLocationsForSku(@RequestParam("parentId") Integer parentId) {
        List<Location> children = locationRepository.findByParentIdOrderByNameAsc(parentId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Location loc : children) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", loc.getId());
            item.put("name", loc.getName());
            item.put("code", loc.getCode());
            item.put("levelType", loc.getLevelType().name());
            item.put("hasChildren", locationRepository.existsByParentId(loc.getId()));
            result.add(item);
        }
        return org.springframework.http.ResponseEntity.ok(result);
    }

    @PostMapping("/{id}/update")
    public String updateSku(
            @PathVariable("id") Integer id,
            @RequestParam("minimumThreshold") Integer minimumThreshold,
            @RequestParam(value = "locationId", required = false) Integer locationId,
            @RequestParam(value = "imageFile", required = false) MultipartFile imageFile,
            RedirectAttributes redirectAttrs) {

        // 1. Lấy SKU gốc từ database
        Sku sku = skuRepository.findByIdWithRelations(id).orElse(null);
        if (sku == null) {
            redirectAttrs.addFlashAttribute("errorMessage", "Không tìm thấy SKU cần cập nhật!");
            return "redirect:/manager/skus";
        }

        // 2. Cập nhật ngưỡng tồn kho tối thiểu
        sku.setMinimumThreshold(minimumThreshold != null ? minimumThreshold : sku.getMinimumThreshold());

        // 3. Cập nhật location (ZONE)
        sku.getLocations().clear();
        if (locationId != null) {
            locationRepository.findById(locationId).ifPresent(loc -> sku.getLocations().add(loc));
        }

        // 4. Xử lý ảnh mới nếu có upload
        if (imageFile != null && !imageFile.isEmpty()) {
            try {
                String newImageUrl = cloudinaryService.uploadFile(imageFile, "skus");
                sku.setImageUrl(newImageUrl);
            } catch (Exception e) {
                redirectAttrs.addFlashAttribute("errorMessage", "Lỗi tải ảnh lên hệ thống: " + e.getMessage());
                return "redirect:/manager/skus/" + id + "/update";
            }
        }

        // 5. Lưu lại
        skuRepository.save(sku);

        redirectAttrs.addFlashAttribute("successMessage", "Cập nhật SKU " + sku.getCode() + " thành công!");
        return "redirect:/manager/skus/" + id;
    }
}
