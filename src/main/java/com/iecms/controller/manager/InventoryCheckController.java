package com.iecms.controller.manager;

import com.iecms.entity.InventoryCheck;
import com.iecms.entity.StorageZone;
import com.iecms.entity.User;
import com.iecms.repository.CategoryRepository;
import com.iecms.repository.InventoryCheckRepository;
import com.iecms.repository.ProductRepository;
import com.iecms.repository.SeasonRepository;
import com.iecms.repository.SkuRepository;
import com.iecms.repository.StorageZoneRepository;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/manager/inventorycheck")
@RequiredArgsConstructor
public class InventoryCheckController {

    private final SkuRepository skuRepo;
    private final UserRepository userRepo;
    private final InventoryCheckRepository inventoryCheckRepo;
    private final StorageZoneRepository storageZoneRepository;
    private final CategoryRepository categoryRepository;
    private final SeasonRepository seasonRepository;
    private final ProductRepository productRepository;

    /**
     * API: Load danh sách SKU kèm số lượng tồn thuộc 1 kệ kho
     */
    @GetMapping("/get-skus-by-zone")
    @ResponseBody
    public ResponseEntity<?> getSkusByZone(@RequestParam("zoneId") Integer zoneId) {
        List<com.iecms.entity.Sku> skus = skuRepo.findActiveByStorageZoneId(zoneId);
        List<Map<String, Object>> result = skus.stream().map(sku -> Map.<String, Object>of(
                "code", sku.getCode(),
                "name", sku.getProduct().getName() + " - " + sku.getColor().getName() + " / " + sku.getSize().getName(),
                "systemQty", sku.getStockQuantity())).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/api/products")
    @ResponseBody
    public ResponseEntity<?> getActiveProducts() {
        List<com.iecms.entity.Product> products = productRepository.findAllActiveProducts();
        List<Map<String, Object>> result = products.stream().map(p -> Map.<String, Object>of(
                "id", p.getId(),
                "name", p.getName(),
                "categoryId", p.getCategory() != null ? p.getCategory().getId() : null,
                "categoryName", p.getCategory() != null ? p.getCategory().getName() : "",
                "seasonId", p.getSeason() != null ? p.getSeason().getId() : null,
                "seasonName", p.getSeason() != null ? p.getSeason().getName() : "")).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/api/skus-by-product")
    @ResponseBody
    public ResponseEntity<?> getSkusByProduct(@RequestParam("productId") Integer productId) {
        List<com.iecms.entity.Sku> skus = skuRepo.findActiveByProductId(productId);
        List<Map<String, Object>> result = skus.stream().map(s -> Map.<String, Object>of(
                "id", s.getId(),
                "code", s.getCode(),
                "productName", s.getProduct() != null ? s.getProduct().getName() : "",
                "colorName", s.getColor() != null ? s.getColor().getName() : "",
                "sizeName", s.getSize() != null ? s.getSize().getName() : "",
                "zoneName", s.getStorageZone() != null ? s.getStorageZone().getName() : "—",
                "stockQuantity", s.getStockQuantity())).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/list")
    public String checkListPage(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "page", defaultValue = "0") int page,
            Model model) {

        int pageSize = 15;
        Pageable pageable = PageRequest.of(page, pageSize);

        InventoryCheck.CheckStatus checkStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                checkStatus = InventoryCheck.CheckStatus.valueOf(status);
            } catch (Exception ignored) {
            }
        }

        Page<InventoryCheck> checkPage = inventoryCheckRepo.searchChecks(keyword, checkStatus, pageable);

        List<StorageZone> warehouseZones = storageZoneRepository.findAll();

        model.addAttribute("checkPage", checkPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("warehouseZones", warehouseZones);
        model.addAttribute("activePage", "manager-inventorycheck-list");
        return "manager/manager_inventorychecklist";
    }

    @GetMapping("/create")
    public String checkCreatePage(Authentication authentication, Model model) {
        model.addAttribute("warehouseZones", storageZoneRepository.findAll());
        model.addAttribute("categories", categoryRepository.findAllByOrderByNameAsc());
        model.addAttribute("seasons", seasonRepository.findAllByOrderByNameAsc());
        if (authentication != null) {
            model.addAttribute("managerEmail", authentication.getName());
            userRepo.findByEmail(authentication.getName())
                    .ifPresent(u -> model.addAttribute("managerName",
                            u.getFullName() != null ? u.getFullName() : u.getEmail()));
        }
        model.addAttribute("activePage", "manager-check-create");
        return "manager/manager_check_create";
    }

    /**
     * POST /create — Tạo phiếu kiểm kê mới theo kiến trúc Header-Item
     *
     * type=PERIODIC → nhận zoneIds[] → tạo 1 InventoryCheck header + N
     * InventoryItem (1 item/SKU)
     * type=CATEGORY → nhận productIds[] → (TODO: thêm sau khi xác nhận frontend)
     * type=AD_HOC → nhận skuIds[] → (TODO: thêm sau khi xác nhận frontend)
     */
    @PostMapping("/create")
    @org.springframework.transaction.annotation.Transactional
    public String createInventoryCheck(
            @RequestParam("type") String type,
            @RequestParam(value = "notes", required = false) String notes,
            @RequestParam(value = "zoneIds", required = false) List<Integer> zoneIds,
            @RequestParam(value = "productIds", required = false) List<Integer> productIds,
            @RequestParam(value = "skuIds", required = false) List<Integer> skuIds,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            // 1. Xác thực manager
            String managerEmail = authentication.getName();
            User manager = userRepo.findByEmail(managerEmail).orElse(null);
            if (manager == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Không thể xác thực thông tin Quản lý.");
                return "redirect:/manager/inventorycheck/create";
            }

            // 2. Parse loại kiểm kê
            InventoryCheck.CheckType checkType;
            try {
                checkType = InventoryCheck.CheckType.valueOf(type);
            } catch (IllegalArgumentException e) {
                redirectAttributes.addFlashAttribute("errorMessage", "Loại kiểm kê không hợp lệ: " + type);
                return "redirect:/manager/inventorycheck/create";
            }

            // 3. Tạo Header
            String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            String checkCode = "ICK-" + dateStr + "-" + String.format("%05d", new Random().nextInt(100000));

            InventoryCheck header = InventoryCheck.builder()
                    .code(checkCode)
                    .type(checkType)
                    .createdBy(manager)
                    .status(InventoryCheck.CheckStatus.PENDING)
                    .notes(notes)
                    .build();

            // 4. Tạo Items theo từng loại
            if (checkType == InventoryCheck.CheckType.PERIODIC) {
                if (zoneIds == null || zoneIds.isEmpty()) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn ít nhất 1 khu vực kệ kho.");
                    return "redirect:/manager/inventorycheck/create";
                }
                List<com.iecms.entity.InventoryItem> items = new java.util.ArrayList<>();
                for (Integer zoneId : zoneIds) {
                    StorageZone zone = storageZoneRepository.findById(zoneId).orElse(null);
                    if (zone == null)
                        continue;
                    List<com.iecms.entity.Sku> skusInZone = skuRepo.findActiveByStorageZoneId(zoneId);
                    for (com.iecms.entity.Sku sku : skusInZone) {
                        items.add(com.iecms.entity.InventoryItem.builder()
                                .inventoryCheck(header)
                                .sku(sku)
                                .systemQty(sku.getStockQuantity())
                                .defectiveQty(0)
                                .isAdjusted(false)
                                .storageZone(sku.getStorageZone())
                                .category(sku.getProduct() != null ? sku.getProduct().getCategory() : null)
                                .build());
                    }
                }
                if (items.isEmpty()) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Không có SKU nào trong các khu vực đã chọn.");
                    return "redirect:/manager/inventorycheck/create";
                }
                header.setItems(items);

            } else if (checkType == InventoryCheck.CheckType.CATEGORY) {
                if (productIds == null || productIds.isEmpty()) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn ít nhất 1 sản phẩm.");
                    return "redirect:/manager/inventorycheck/create";
                }
                List<com.iecms.entity.InventoryItem> items = new java.util.ArrayList<>();
                for (Integer productId : productIds) {
                    com.iecms.entity.Product product = productRepository.findById(productId).orElse(null);
                    if (product == null)
                        continue;
                    List<com.iecms.entity.Sku> skus = skuRepo.findActiveByProductId(productId);
                    for (com.iecms.entity.Sku sku : skus) {
                        items.add(com.iecms.entity.InventoryItem.builder()
                                .inventoryCheck(header)
                                .sku(sku)
                                .systemQty(sku.getStockQuantity())
                                .defectiveQty(0)
                                .isAdjusted(false)
                                .storageZone(sku.getStorageZone())
                                .category(sku.getProduct() != null ? sku.getProduct().getCategory() : null)
                                .build());
                    }
                }
                if (items.isEmpty()) {
                    redirectAttributes.addFlashAttribute("errorMessage",
                            "Không có SKU nào thuộc các sản phẩm đã chọn.");
                    return "redirect:/manager/inventorycheck/create";
                }
                header.setItems(items);

            } else if (checkType == InventoryCheck.CheckType.AD_HOC) {
                if (skuIds == null || skuIds.isEmpty()) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn ít nhất 1 SKU.");
                    return "redirect:/manager/inventorycheck/create";
                }
                List<com.iecms.entity.InventoryItem> items = new java.util.ArrayList<>();
                for (Integer skuId : skuIds) {
                    com.iecms.entity.Sku sku = skuRepo.findById(skuId).orElse(null);
                    if (sku == null)
                        continue;
                    items.add(com.iecms.entity.InventoryItem.builder()
                            .inventoryCheck(header)
                            .sku(sku)
                            .systemQty(sku.getStockQuantity())
                            .defectiveQty(0)
                            .isAdjusted(false)
                            .storageZone(sku.getStorageZone())
                            .category(sku.getProduct() != null ? sku.getProduct().getCategory() : null)
                            .build());
                }
                if (items.isEmpty()) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy SKU hợp lệ.");
                    return "redirect:/manager/inventorycheck/create";
                }
                header.setItems(items);
            }

            // 5. Lưu Header (cascade sẽ tự lưu Items)
            inventoryCheckRepo.save(header);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Tạo phiếu kiểm kê " + checkCode + " thành công với " +
                            (header.getItems() != null ? header.getItems().size() : 0) + " SKU.");
            return "redirect:/manager/inventorycheck/list";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Đã xảy ra lỗi hệ thống khi tạo phiếu: " + e.getMessage());
            return "redirect:/manager/inventorycheck/create";
        }
    }

    @GetMapping("/detail")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public String showDetail(@RequestParam("code") String code, Model model, RedirectAttributes redirectAttributes) {
        // Tìm phiếu kiểm kê bằng code
        InventoryCheck ic = inventoryCheckRepo.findAll().stream()
                .filter(x -> x.getCode().equals(code))
                .findFirst()
                .orElse(null);

        if (ic == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy phiếu kiểm kê: " + code);
            return "redirect:/manager/inventorycheck/list";
        }

        // Tải trước tập hợp items và các quan hệ lazy của item
        ic.getItems().forEach(item -> {
            if (item.getSku() != null) {
                item.getSku().getCode();
                if (item.getSku().getProduct() != null) {
                    item.getSku().getProduct().getName();
                }
            }
            if (item.getStorageZone() != null) {
                item.getStorageZone().getName();
            }
            if (item.getCategory() != null) {
                item.getCategory().getName();
            }
        });

        model.addAttribute("check", ic);
        return "manager/manager_inventorycheckdetail";
    }
}
