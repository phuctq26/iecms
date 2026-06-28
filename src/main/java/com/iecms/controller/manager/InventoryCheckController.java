package com.iecms.controller.manager;

import com.iecms.entity.InventoryCheck;
import com.iecms.entity.Sku;
import com.iecms.entity.StorageZone;
import com.iecms.entity.User;
import com.iecms.repository.InventoryCheckRepository;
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
import java.util.ArrayList;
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
    private final jakarta.persistence.EntityManager entityManager;

    @jakarta.annotation.PostConstruct
    @org.springframework.transaction.annotation.Transactional
    public void initDatabaseMigration() {
        try {
            entityManager.createNativeQuery("ALTER TABLE inventory_checks MODIFY COLUMN assigned_staff INT NULL")
                    .executeUpdate();
            System.out
                    .println("[DATABASE-MIGRATION] Successfully altered inventory_checks.assigned_staff to NULLABLE.");
        } catch (Exception e) {
            System.out.println("[DATABASE-MIGRATION] Alter table warning (may have already run): " + e.getMessage());
        }
    }

    /**
     * API load danh sách các SKU kèm số lượng tồn hệ thống thuộc 1 Kệ kho (Zone) cụ
     * thể
     */
    @GetMapping("/get-skus-by-zone")
    @ResponseBody
    public ResponseEntity<?> getSkusByZone(@RequestParam("zoneId") Integer zoneId) {
        List<Sku> skus = skuRepo.findActiveByStorageZoneId(zoneId);
        List<Map<String, Object>> result = skus.stream().map(sku -> Map.<String, Object>of(
                "code", sku.getCode(),
                "name", sku.getProduct().getName() + " - " + sku.getColor().getName() + " / " + sku.getSize().getName(),
                "systemQty", sku.getStockQuantity())).collect(Collectors.toList());
        return ResponseEntity.ok(result);
    }

    @GetMapping("/list")
    public String checkListPage(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "zoneId", required = false) Integer zoneId,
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

        Page<InventoryCheck> checkPage = inventoryCheckRepo.searchChecks(
                keyword, checkStatus, zoneId, pageable);

        List<StorageZone> warehouseZones = storageZoneRepository.findAll();

        model.addAttribute("checkPage", checkPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedZoneId", zoneId);
        model.addAttribute("warehouseZones", warehouseZones);
        model.addAttribute("activePage", "manager-inventorycheck-list");
        return "manager/manager_inventorychecklist";
    }

    @GetMapping("/create")
    public String checkCreatePage(Model model) {
        // Nạp danh sách các kệ kho (Storage Zone)
        List<StorageZone> warehouseZones = storageZoneRepository.findAll();
        model.addAttribute("warehouseZones", warehouseZones);
        model.addAttribute("activePage", "manager-check-create");
        return "manager/manager_check_create";
    }

    @PostMapping("/create")
    public String createInventoryCheck(
            @RequestParam("zoneId") Integer zoneId,
            @RequestParam(value = "notes", required = false) String notes,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            // 1. Kiểm tra StorageZone
            StorageZone zone = storageZoneRepository.findById(zoneId).orElse(null);
            if (zone == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Khu vực kệ kho được chọn không tồn tại.");
                return "redirect:/manager/inventorycheck/create";
            }

            // 2. Tìm tất cả các SKU thuộc Kệ kho này
            List<Sku> skusInZone = skuRepo.findActiveByStorageZoneId(zoneId);
            if (skusInZone.isEmpty()) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "Không có biến thể SKU nào đang ở kệ kho này để kiểm kê.");
                return "redirect:/manager/inventorycheck/create";
            }

            // 3. Lấy thông tin Manager tạo phiếu
            String managerEmail = authentication.getName();
            User manager = userRepo.findByEmail(managerEmail).orElse(null);
            if (manager == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Không thể xác thực thông tin Quản lý.");
                return "redirect:/manager/inventorycheck/create";
            }

            List<InventoryCheck> checksToSave = new ArrayList<>();
            String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            Random random = new Random();

            // 4. Tạo phiếu kiểm kê cho từng SKU trong Kệ kho
            for (Sku sku : skusInZone) {
                // Generate mã code unique cho từng phiếu kiểm (ICK-YYYYMMDD-XXXXX)
                String checkCode = "ICK-" + dateStr + "-" + String.format("%05d", random.nextInt(100000));

                InventoryCheck check = InventoryCheck.builder()
                        .code(checkCode)
                        .sku(sku)
                        .createdBy(manager)
                        .assignedStaff(null) // Để null để nhân viên tự nhận sau
                        .systemQty(sku.getStockQuantity())
                        .defectiveQty(0)
                        .status(InventoryCheck.CheckStatus.PENDING)
                        .notes(notes)
                        .referenceSoCode(null) // Đã bỏ theo yêu cầu
                        .createdAt(LocalDateTime.now())
                        .build();

                checksToSave.add(check);
            }

            inventoryCheckRepo.saveAll(checksToSave);

            redirectAttributes.addFlashAttribute("successMessage",
                    "Tạo thành công " + checksToSave.size() + " phiếu kiểm kê cho toàn bộ SKU ở kệ: " + zone.getName());
            return "redirect:/manager/inventorycheck/list";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Đã xảy ra lỗi hệ thống khi tạo phiếu: " + e.getMessage());
            return "redirect:/manager/inventorycheck/create";
        }
    }
}
