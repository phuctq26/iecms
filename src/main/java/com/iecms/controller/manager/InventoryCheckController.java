package com.iecms.controller.manager;

import com.iecms.entity.*;
import com.iecms.repository.CategoryRepository;
import com.iecms.repository.InventoryCheckRepository;
import com.iecms.repository.InventoryItemRepository;
import com.iecms.repository.InventoryLogRepository;
import com.iecms.repository.ProductRepository;
import com.iecms.repository.SeasonRepository;
import com.iecms.repository.SkuRepository;
import com.iecms.repository.LocationRepository;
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

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/manager/inventorycheck")
@RequiredArgsConstructor
public class InventoryCheckController {

    private final SkuRepository skuRepo;
    private final UserRepository userRepo;
    private final InventoryCheckRepository inventoryCheckRepo;
    private final LocationRepository locationRepository;
    private final CategoryRepository categoryRepository;
    private final SeasonRepository seasonRepository;
    private final ProductRepository productRepository;
    private final InventoryItemRepository itemRepo;
    private final InventoryLogRepository inventoryLogRepository;

    /**
     * API: Load danh sách SKU kèm số lượng tồn thuộc 1 kệ kho
     */
    @GetMapping("/get-skus-by-zone")
    @ResponseBody
    public ResponseEntity<?> getSkusByZone(@RequestParam("locationId") Integer locationId) {
        // Lấy tất cả Location con (bao gồm chính nó) rồi tìm SKU
        List<Location> allDescendants = locationRepository.findAllDescendants(locationId);
        List<Integer> locationIds = allDescendants.stream().map(Location::getId).collect(java.util.stream.Collectors.toList());
        if (locationIds.isEmpty()) locationIds = List.of(locationId);
        List<Sku> skus = skuRepo.findActiveByLocationIds(locationIds);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Sku sku : skus) {
            Map<String, Object> item = new HashMap<>();
            item.put("code", sku.getCode());
            item.put("name",
                    sku.getProduct().getName() + " - " + sku.getColor().getName() + " / " + sku.getSize().getName());
            item.put("systemQty", sku.getStockQuantity());
            result.add(item);
        }
        return ResponseEntity.ok(result);
    }

    /**
     * API: Lấy danh sách Location con trực tiếp theo parent ID.
     * Dùng cho bộ lọc phân tầng 6 cấp trong form tạo phiếu kiểm kê.
     */
    @GetMapping("/api/locations/children")
    @ResponseBody
    public ResponseEntity<?> getChildLocations(@RequestParam("parentId") Integer parentId) {
        List<Location> children = locationRepository.findByParentIdOrderByNameAsc(parentId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Location loc : children) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", loc.getId());
            item.put("name", loc.getName());
            item.put("code", loc.getCode());
            item.put("levelType", loc.getLevelType().name());
            item.put("hasChildren", loc.getChildren() != null && !loc.getChildren().isEmpty());
            result.add(item);
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/api/products")
    @ResponseBody
    public ResponseEntity<?> getActiveProducts() {
        List<Product> products = productRepository.findAllActiveProducts();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Product p : products) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", p.getId());
            item.put("name", p.getName());
            item.put("categoryId", p.getCategory() != null ? p.getCategory().getId() : null);
            item.put("categoryName", p.getCategory() != null ? p.getCategory().getName() : "");
            item.put("seasonId", p.getSeason() != null ? p.getSeason().getId() : null);
            item.put("seasonName", p.getSeason() != null ? p.getSeason().getName() : "");
            result.add(item);
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/api/skus-by-product")
    @ResponseBody
    public ResponseEntity<?> getSkusByProduct(@RequestParam("productId") Integer productId) {
        List<Sku> skus = skuRepo.findActiveByProductId(productId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Sku s : skus) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", s.getId());
            item.put("code", s.getCode());
            item.put("productName", s.getProduct() != null ? s.getProduct().getName() : "");
            item.put("colorName", s.getColor() != null ? s.getColor().getName() : "");
            item.put("sizeName", s.getSize() != null ? s.getSize().getName() : "");
            item.put("locationName", com.iecms.service.SkuService.buildLocationDisplayName(s.getLocations()));
            item.put("stockQuantity", s.getStockQuantity());
            result.add(item);
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/list")
    public String checkListPage(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "dateRange", required = false) String dateRange,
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

        InventoryCheck.CheckType checkType = null;
        if (type != null && !type.isBlank()) {
            try {
                checkType = InventoryCheck.CheckType.valueOf(type);
            } catch (Exception ignored) {
            }
        }

        LocalDateTime startDate = null;
        LocalDateTime endDate = null;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d/M/yyyy");
        if (dateRange != null && !dateRange.trim().isEmpty()) {
            try {
                if (dateRange.contains(" đến ")) {
                    String[] dates = dateRange.split(" đến ");
                    startDate = LocalDate.parse(dates[0].trim(), formatter).atStartOfDay();
                    endDate = LocalDate.parse(dates[1].trim(), formatter).atTime(LocalTime.MAX);
                } else {
                    startDate = LocalDate.parse(dateRange.trim(), formatter).atStartOfDay();
                    endDate = startDate.toLocalDate().atTime(LocalTime.MAX);
                }
            } catch (Exception ignored) {
            }
        }

        Page<InventoryCheck> checkPage = inventoryCheckRepo.searchChecks(keyword, checkStatus, checkType, startDate, endDate, pageable);

        // Lấy danh sách Location cấp ZONE cho dropdown lọc
        List<Location> warehouseZones = locationRepository.findByLevelTypeOrderByNameAsc(Location.LevelType.ZONE);

        model.addAttribute("checkPage", checkPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedType", type);
        model.addAttribute("dateRange", dateRange);
        model.addAttribute("warehouseZones", warehouseZones);
        model.addAttribute("activePage", "manager-inventorycheck-list");
        model.addAttribute("isPendingPage", false);
        return "manager/manager_inventorychecklist";
    }

    @GetMapping("/list/pending")
    public String checkListPendingPage(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "dateRange", required = false) String dateRange,
            @RequestParam(value = "page", defaultValue = "0") int page,
            Model model) {

        int pageSize = 15;
        Pageable pageable = PageRequest.of(page, pageSize);

        InventoryCheck.CheckType checkType = null;
        if (type != null && !type.isBlank()) {
            try {
                checkType = InventoryCheck.CheckType.valueOf(type);
            } catch (Exception ignored) {
            }
        }

        LocalDateTime startDate = null;
        LocalDateTime endDate = null;
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d/M/yyyy");
        if (dateRange != null && !dateRange.trim().isEmpty()) {
            try {
                if (dateRange.contains(" đến ")) {
                    String[] dates = dateRange.split(" đến ");
                    startDate = LocalDate.parse(dates[0].trim(), formatter).atStartOfDay();
                    endDate = LocalDate.parse(dates[1].trim(), formatter).atTime(LocalTime.MAX);
                } else {
                    startDate = LocalDate.parse(dateRange.trim(), formatter).atStartOfDay();
                    endDate = startDate.toLocalDate().atTime(LocalTime.MAX);
                }
            } catch (Exception ignored) {
            }
        }

        Page<InventoryCheck> checkPage = inventoryCheckRepo.searchChecks(keyword, InventoryCheck.CheckStatus.REVIEWING, checkType,
                startDate, endDate, pageable);

        // Lấy danh sách Location cấp ZONE cho dropdown lọc
        List<Location> warehouseZones = locationRepository.findByLevelTypeOrderByNameAsc(Location.LevelType.ZONE);

        model.addAttribute("checkPage", checkPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", "REVIEWING");
        model.addAttribute("selectedType", type);
        model.addAttribute("dateRange", dateRange);
        model.addAttribute("warehouseZones", warehouseZones);
        model.addAttribute("activePage", "manager-inventorycheck-list");
        model.addAttribute("isPendingPage", true);
        return "manager/manager_inventorychecklist";
    }

    @GetMapping("/create")
    public String checkCreatePage(Authentication authentication, Model model) {
        // Lấy danh sách Zone (cấp ZONE) cho form tạo phiếu
        model.addAttribute("warehouseZones", locationRepository.findByLevelTypeOrderByNameAsc(Location.LevelType.ZONE));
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
                    .assignedStaff(null)
                    .status(InventoryCheck.CheckStatus.PENDING)
                    .notes(notes)
                    .build();

            // 4. Tạo Items theo từng loại
            if (checkType == InventoryCheck.CheckType.PERIODIC) {
                if (zoneIds == null || zoneIds.isEmpty()) {
                    redirectAttributes.addFlashAttribute("errorMessage", "Vui lòng chọn ít nhất 1 khu vực kệ kho.");
                    return "redirect:/manager/inventorycheck/create";
                }
                List<InventoryItem> items = new java.util.ArrayList<>();
                for (Integer locationId : zoneIds) {
                    // Lấy tất cả Location con (bao gồm chính nó) rồi tìm SKU
                    List<Location> descendants = locationRepository.findAllDescendants(locationId);
                    List<Integer> locationIds = descendants.stream()
                            .map(Location::getId).collect(Collectors.toList());
                    if (locationIds.isEmpty()) locationIds = List.of(locationId);
                    List<Sku> skusInLocation = skuRepo.findActiveByLocationIds(locationIds);
                    Location location = locationRepository.findById(locationId).orElse(null);
                    for (Sku sku : skusInLocation) {
                        // Tránh trùng SKU
                        boolean alreadyAdded = items.stream().anyMatch(it -> it.getSku().getId() == sku.getId());
                        if (!alreadyAdded) {
                            items.add(InventoryItem.builder()
                                    .inventoryCheck(header)
                                    .sku(sku)
                                    .systemQty(sku.getStockQuantity())
                                    .defectiveQty(0)
                                    .isAdjusted(false)
                                    .location(location)
                                    .category(sku.getProduct() != null ? sku.getProduct().getCategory() : null)
                                    .build());
                        }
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
                List<InventoryItem> items = new java.util.ArrayList<>();
                for (Integer productId : productIds) {
                    Product product = productRepository.findById(productId).orElse(null);
                    if (product == null)
                        continue;
                    List<Sku> skus = skuRepo.findActiveByProductId(productId);
                    for (Sku sku : skus) {
                        items.add(InventoryItem.builder()
                                .inventoryCheck(header)
                                .sku(sku)
                                .systemQty(sku.getStockQuantity())
                                .defectiveQty(0)
                                .isAdjusted(false)
                                .location(null)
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
                List<InventoryItem> items = new java.util.ArrayList<>();
                for (Integer skuId : skuIds) {
                    Sku sku = skuRepo.findById(skuId).orElse(null);
                    if (sku == null)
                        continue;
                    items.add(InventoryItem.builder()
                            .inventoryCheck(header)
                            .sku(sku)
                            .systemQty(sku.getStockQuantity())
                            .defectiveQty(0)
                            .isAdjusted(false)
                            .location(null)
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
        InventoryCheck ic = null;
        for (InventoryCheck x : inventoryCheckRepo.findAll()) {
            if (x.getCode().equals(code)) {
                ic = x;
                break;
            }
        }

        if (ic == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy phiếu kiểm kê: " + code);
            return "redirect:/manager/inventorycheck/list";
        }

        // Tải trước các quan hệ lazy của InventoryCheck
        if (ic.getCreatedBy() != null) {
            ic.getCreatedBy().getFullName();
            ic.getCreatedBy().getEmail();
        }
        if (ic.getAssignedStaff() != null) {
            ic.getAssignedStaff().getFullName();
            ic.getAssignedStaff().getEmail();
        }
        if (ic.getAdjustedBy() != null) {
            ic.getAdjustedBy().getFullName();
            ic.getAdjustedBy().getEmail();
        }

        // Tải trước tập hợp items và các quan hệ lazy của item
        for (InventoryItem item : ic.getItems()) {
            if (item.getSku() != null) {
                item.getSku().getCode();
                if (item.getSku().getProduct() != null) {
                    item.getSku().getProduct().getName();
                }
                if (item.getSku().getColor() != null) {
                    item.getSku().getColor().getName();
                }
                if (item.getSku().getSize() != null) {
                    item.getSku().getSize().getName();
                }
            }
            if (item.getLocation() != null) {
                item.getLocation().getName();
            }
            if (item.getCategory() != null) {
                item.getCategory().getName();
            }
        }

        model.addAttribute("check", ic);
        return "manager/manager_inventorycheckdetail";
    }

    @PostMapping("/cancel")
    public String cancelCheckFromList(
            @RequestParam("code") String checkCode,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            if (authentication == null) {
                return "redirect:/login";
            }

            InventoryCheck check = null;
            for (InventoryCheck c : inventoryCheckRepo.findAll()) {
                if (c.getCode().equals(checkCode)) {
                    check = c;
                    break;
                }
            }
            if (check == null) {
                throw new IllegalArgumentException("Không tìm thấy phiếu kiểm kê: " + checkCode);
            }

            if (check.getStatus() != InventoryCheck.CheckStatus.PENDING) {
                throw new IllegalStateException("Chỉ có thể hủy phiếu kiểm kê ở trạng thái Chờ kiểm.");
            }

            check.setStatus(InventoryCheck.CheckStatus.CANCELED);
            inventoryCheckRepo.save(check);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Hủy bỏ phiếu kiểm kê thành công: " + check.getCode());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể hủy phiếu: " + e.getMessage());
        }

        return "redirect:/manager/inventorycheck/list";
    }

    @PostMapping("/detail/cancel")
    public String cancelCheck(
            @RequestParam("code") String checkCode,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            if (authentication == null) {
                return "redirect:/login";
            }
            User currentUser = userRepo.findByEmail(authentication.getName()).orElseThrow();

            InventoryCheck check = null;
            for (InventoryCheck c : inventoryCheckRepo.findAll()) {
                if (c.getCode().equals(checkCode)) {
                    check = c;
                    break;
                }
            }
            if (check == null) {
                throw new IllegalArgumentException("Không tìm thấy phiếu kiểm kê: " + checkCode);
            }

            if (check.getStatus() == InventoryCheck.CheckStatus.COMPLETED
                    || check.getStatus() == InventoryCheck.CheckStatus.CANCELED) {
                throw new IllegalStateException("Không thể hủy phiếu kiểm kê đã hoàn thành hoặc đã hủy.");
            }

            check.setStatus(InventoryCheck.CheckStatus.CANCELED);
            inventoryCheckRepo.save(check);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Hủy bỏ phiếu kiểm kê thành công: " + check.getCode());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể hủy phiếu: " + e.getMessage());
        }

        return "redirect:/manager/inventorycheck/detail?code=" + checkCode;
    }

    @PostMapping("/detail/approve-adjustments")
    @org.springframework.transaction.annotation.Transactional
    public String approveAdjustments(
            @RequestParam("code") String checkCode,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            if (authentication == null) {
                return "redirect:/login";
            }
            User currentUser = userRepo.findByEmail(authentication.getName()).orElseThrow();

            InventoryCheck check = inventoryCheckRepo.findByCode(checkCode);
            if (check == null) {
                throw new IllegalArgumentException("Không tìm thấy phiếu kiểm kê: " + checkCode);
            }

            if (check.getStatus() != InventoryCheck.CheckStatus.REVIEWING) {
                throw new IllegalStateException("Phiếu kiểm kê phải ở trạng thái Chờ duyệt.");
            }

            List<InventoryItem> items = itemRepo.findByInventoryCheckIdWithDetails(check.getId());

            // 1. Kiểm tra xem tất cả các dòng hàng đã đếm xong chưa
            for (var item : items) {
                // Nếu phát hiện dòng hàng nào chưa được kiểm đếm (ActualQty bằng null)
                if (item.getActualQty() == null) {
                    throw new IllegalStateException("Vẫn còn dòng hàng chưa hoàn thành kiểm đếm.");
                }
            }

            // 2. Thực hiện điều chỉnh tồn kho và ghi nhật ký log
            for (InventoryItem item : items) {
                Sku sku = item.getSku();
                int stockBefore = sku.getStockQuantity();
                int stockAfter = item.getActualQty(); // Con số thực tế đếm được

                // Nếu có chênh lệch tồn kho
                if (stockBefore != stockAfter) {
                    sku.setStockQuantity(stockAfter);
                    skuRepo.save(sku);

                    // Ghi log thay đổi kho
                    InventoryLog.ChangeType changeType = (stockAfter > stockBefore)
                            ? InventoryLog.ChangeType.INCREASE
                            : InventoryLog.ChangeType.DECREASE;

                    inventoryLogRepository.save(InventoryLog.builder()
                            .sku(sku)
                            .adjustSrc(InventoryLog.AdjustSrc.INVENTORY_CHECK)
                            .changeType(changeType)
                            .stockBefore(stockBefore)
                            .stockAfter(stockAfter)
                            .reason("Cân tồn sau kiểm kê phiếu " + check.getCode() + ". Lý do kiểm đếm: "
                                    + item.getReason())
                            .referenceCode(check.getCode())
                            .performedBy(currentUser)
                            .build());
                }
                item.setAdjusted(true);
                itemRepo.save(item);
            }

            // 3. Cập nhật trạng thái phiếu tổng thành COMPLETED
            check.setStatus(InventoryCheck.CheckStatus.COMPLETED);
            check.setAdjustedAt(LocalDateTime.now());
            check.setAdjustedBy(currentUser);
            inventoryCheckRepo.save(check);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Duyệt điều chỉnh và cân tồn thành công cho phiếu: " + check.getCode());

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể duyệt điều chỉnh: " + e.getMessage());
        }

        return "redirect:/manager/inventorycheck/detail?code=" + checkCode;
    }
}
