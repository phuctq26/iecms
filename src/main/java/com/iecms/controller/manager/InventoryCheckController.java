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

import com.iecms.service.InventoryCheckService;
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
    private final InventoryCheckService inventoryCheckService;

    /**
     * API: Load danh sách SKU kèm số lượng tồn thuộc 1 kệ kho
     */
    @GetMapping("/get-skus-by-zone")
    @ResponseBody
    public ResponseEntity<?> getSkusByZone(@RequestParam("locationId") Integer locationId) {
        // Lấy tất cả Location con (bao gồm chính nó) rồi tìm SKU
        List<Location> allDescendants = locationRepository.findAllDescendants(locationId);
        List<Integer> locationIds = allDescendants.stream().map(Location::getId)
                .collect(java.util.stream.Collectors.toList());
        if (locationIds.isEmpty())
            locationIds = List.of(locationId);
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
     * API: Lấy danh sách Location gốc (root, không có parent = cấp WAREHOUSE).
     * Dùng cho bộ lọc phân tầng cấp đầu tiên trong form tạo phiếu kiểm kê.
     */
    @GetMapping("/api/locations/roots")
    @ResponseBody
    public ResponseEntity<?> getRootLocations() {
        List<Location> roots = locationRepository.findRootLocations();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Location loc : roots) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", loc.getId());
            item.put("name", loc.getName());
            item.put("code", loc.getCode());
            item.put("levelType", loc.getLevelType().name());
            item.put("hasChildren", locationRepository.existsByParentId(loc.getId()));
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
            item.put("hasChildren", locationRepository.existsByParentId(loc.getId()));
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

        Page<InventoryCheck> checkPage = inventoryCheckRepo.searchChecks(keyword, checkStatus, checkType, startDate,
                endDate, pageable);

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

    /** Redirect cũ /list/pending → /list (đã xóa trang riêng) */
    @GetMapping("/list/pending")
    public String checkListPendingRedirect() {
        return "redirect:/manager/inventorycheck/list";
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

            // 2. Gọi service tạo phiếu kiểm kê (Service xử lý giao dịch)
            String checkCode = inventoryCheckService.createCheck(type, notes, zoneIds, productIds, skuIds, manager);

            // 3. Lấy số lượng SKU đã được thêm
            InventoryCheck checkHeader = inventoryCheckRepo.findByCode(checkCode);
            int skuCount = (checkHeader != null) ? itemRepo.countByInventoryCheckId(checkHeader.getId()) : 0;

            redirectAttributes.addFlashAttribute("successMessage",
                    "Tạo phiếu kiểm kê " + checkCode + " thành công với " + skuCount + " SKU.");
            return "redirect:/manager/inventorycheck/list";

        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/manager/inventorycheck/create";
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

        // Sắp xếp danh sách items theo đường dẫn vị trí để gom nhóm gọn gàng
        List<InventoryItem> sortedItems = new ArrayList<>(ic.getItems());
        sortedItems.sort(Comparator.comparing(InventoryItem::getLocationPath, Comparator.nullsLast(String::compareTo)));

        model.addAttribute("check", ic);
        model.addAttribute("items", sortedItems);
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
    public String approveAdjustments(
            @RequestParam("code") String checkCode,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            if (authentication == null) {
                return "redirect:/login";
            }
            User currentUser = userRepo.findByEmail(authentication.getName()).orElseThrow();

            inventoryCheckService.approveAdjustments(checkCode, currentUser);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Duyệt điều chỉnh và cân tồn thành công cho phiếu: " + checkCode);

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể duyệt điều chỉnh: " + e.getMessage());
        }

        return "redirect:/manager/inventorycheck/detail?code=" + checkCode;
    }

    private String getFullLocationPath(Location loc) {
        if (loc == null) return "—";
        List<String> parts = new ArrayList<>();
        Location current = loc;
        while (current != null) {
            parts.add(0, current.getName());
            current = current.getParent();
        }
        return String.join(" > ", parts);
    }

    @GetMapping("/edit")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public String showEditForm(@RequestParam("code") String code, Authentication authentication, Model model, RedirectAttributes redirectAttributes) {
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

        if (ic.getStatus() != InventoryCheck.CheckStatus.PENDING) {
            redirectAttributes.addFlashAttribute("errorMessage", "Chỉ có thể chỉnh sửa phiếu kiểm kê ở trạng thái Chờ kiểm.");
            return "redirect:/manager/inventorycheck/detail?code=" + code;
        }

        model.addAttribute("check", ic);
        model.addAttribute("categories", categoryRepository.findAllByOrderByNameAsc());
        model.addAttribute("seasons", seasonRepository.findAllByOrderByNameAsc());

        if (authentication != null) {
            model.addAttribute("managerEmail", authentication.getName());
            userRepo.findByEmail(authentication.getName())
                    .ifPresent(u -> model.addAttribute("managerName",
                            u.getFullName() != null ? u.getFullName() : u.getEmail()));
        }

        // Tải trước các items và sku details
        for (InventoryItem item : ic.getItems()) {
            if (item.getSku() != null) {
                item.getSku().getCode();
                if (item.getSku().getProduct() != null) {
                    item.getSku().getProduct().getName();
                }
                if (item.getSku().getLocations() != null) {
                    for (Location loc : item.getSku().getLocations()) {
                        Location current = loc;
                        while (current != null) {
                            current.getName();
                            current = current.getParent();
                        }
                    }
                }
            }
            if (item.getLocation() != null) {
                item.getLocation().getName();
            }
        }

        // Build danh sách đã chọn cũ dựa trên hình thức kiểm
        if (ic.getType() == InventoryCheck.CheckType.PERIODIC) {
            List<Map<String, Object>> selectedZones = ic.getItems().stream()
                    .map(InventoryItem::getLocation)
                    .filter(Objects::nonNull)
                    .distinct()
                    .map(loc -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("id", loc.getId());
                        map.put("name", loc.getName());
                        map.put("levelLabel", loc.getLevelType().name());
                        map.put("path", getFullLocationPath(loc));
                        return map;
                    })
                    .collect(Collectors.toList());
            model.addAttribute("selectedZones", selectedZones);
        } else if (ic.getType() == InventoryCheck.CheckType.CATEGORY) {
            List<Map<String, Object>> selectedProducts = ic.getItems().stream()
                    .map(InventoryItem::getSku)
                    .filter(Objects::nonNull)
                    .map(Sku::getProduct)
                    .filter(Objects::nonNull)
                    .distinct()
                    .map(prod -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("id", prod.getId());
                        map.put("name", prod.getName());
                        map.put("code", prod.getCode());
                        return map;
                    })
                    .collect(Collectors.toList());
            model.addAttribute("selectedProducts", selectedProducts);
        } else if (ic.getType() == InventoryCheck.CheckType.AD_HOC) {
            List<Map<String, Object>> selectedSkus = ic.getItems().stream()
                    .map(InventoryItem::getSku)
                    .filter(Objects::nonNull)
                    .distinct()
                    .map(sku -> {
                        Map<String, Object> map = new HashMap<>();
                        map.put("id", sku.getId());
                        map.put("code", sku.getCode());
                        map.put("name", sku.getProduct().getName() + " - " + sku.getColor().getName() + " / " + sku.getSize().getName());
                        map.put("stockQuantity", sku.getStockQuantity());
                        // Lấy location của SKU
                        String locPath = "Chưa phân khu";
                        if (sku.getLocations() != null && !sku.getLocations().isEmpty()) {
                            locPath = getFullLocationPath(sku.getLocations().iterator().next());
                        }
                        map.put("locationPath", locPath);
                        return map;
                    })
                    .collect(Collectors.toList());
            model.addAttribute("selectedSkus", selectedSkus);
        }

        model.addAttribute("activePage", "manager-check-list");
        return "manager/manager_check_edit";
    }

    @PostMapping("/edit")
    public String editInventoryCheck(
            @RequestParam("code") String checkCode,
            @RequestParam("notes") String notes,
            @RequestParam(value = "zoneIds", required = false) List<Integer> zoneIds,
            @RequestParam(value = "productIds", required = false) List<Integer> productIds,
            @RequestParam(value = "skuIds", required = false) List<Integer> skuIds,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            if (authentication == null) {
                return "redirect:/login";
            }
            User currentUser = userRepo.findByEmail(authentication.getName()).orElseThrow();

            inventoryCheckService.updateCheck(checkCode, notes, zoneIds, productIds, skuIds, currentUser);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Cập nhật phiếu kiểm kê thành công: " + checkCode);

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/manager/inventorycheck/edit?code=" + checkCode;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể cập nhật phiếu kiểm kê: " + e.getMessage());
            return "redirect:/manager/inventorycheck/edit?code=" + checkCode;
        }

        return "redirect:/manager/inventorycheck/detail?code=" + checkCode;
    }

    @PostMapping("/delete")
    public String deleteInventoryCheck(
            @RequestParam("code") String checkCode,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            if (authentication == null) {
                return "redirect:/login";
            }

            inventoryCheckService.deleteCheck(checkCode);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Xóa phiếu kiểm kê thành công: " + checkCode);

        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/manager/inventorycheck/detail?code=" + checkCode;
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể xóa phiếu kiểm kê: " + e.getMessage());
            return "redirect:/manager/inventorycheck/detail?code=" + checkCode;
        }

        return "redirect:/manager/inventorycheck/list";
    }
}
