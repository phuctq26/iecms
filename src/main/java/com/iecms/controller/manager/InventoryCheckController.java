package com.iecms.controller.manager;

import com.iecms.entity.InventoryCheck;
import com.iecms.entity.Sku;
import com.iecms.entity.User;
import com.iecms.repository.InventoryCheckRepository;
import com.iecms.repository.SkuRepository;
import com.iecms.repository.UserRepository;
import com.iecms.service.UserService;
import lombok.RequiredArgsConstructor;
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

@Controller
@RequestMapping("/manager/inventorycheck")
@RequiredArgsConstructor
public class InventoryCheckController {

    private final SkuRepository skuRepo;
    private final UserService userService;
    private final UserRepository userRepo;
    private final InventoryCheckRepository inventoryCheckRepo;

    @GetMapping("/get-system-qty")
    @ResponseBody
    public ResponseEntity<?> getSystemQty(@RequestParam("skuId") Integer skuId) {
        return skuRepo.findByIdWithRelations(skuId)
                .map(sku -> {
                    String zoneName = sku.getStorageZone() != null ? sku.getStorageZone().getName() : "Chưa gắn kệ";
                    return ResponseEntity.ok(Map.of(
                            "systemQty", sku.getStockQuantity(),
                            "storageZoneName", zoneName
                    ));
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/create")
    public String checkCreatePage(Model model) {
        // Fetch all active SKUs and active warehouse staffs for selection options
        List<Sku> skus = skuRepo.findAllWithRelations();
        List<User> staffs = userService.getAllActiveStaffs();

        model.addAttribute("skus", skus);
        model.addAttribute("staffs", staffs);
        model.addAttribute("activePage", "manager-check-create");

        return "manager/manager_check_create";
    }

    @PostMapping("/create")
    public String createInventoryCheck(
            @RequestParam("skuId") Integer skuId,
            @RequestParam("assignedStaffId") Integer assignedStaffId,
            @RequestParam(value = "referenceSoCode", required = false) String referenceSoCode,
            @RequestParam(value = "notes", required = false) String notes,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        try {
            // 1. Validate Sku
            Sku sku = skuRepo.findById(skuId).orElse(null);
            if (sku == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Biến thể SKU được chọn không tồn tại.");
                return "redirect:/manager/inventorycheck/create";
            }

            // 2. Validate Staff (Must be active and must have STAFF role)
            User staff = userService.findById(assignedStaffId).orElse(null);
            if (staff == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Nhân viên kho được chọn không tồn tại.");
                return "redirect:/manager/inventorycheck/create";
            }
            if (!staff.isActive()) {
                redirectAttributes.addFlashAttribute("errorMessage",
                        "Nhân viên kho được chọn hiện đang bị vô hiệu hóa.");
                return "redirect:/manager/inventorycheck/create";
            }
            if (staff.getRole() == null || !"STAFF".equals(staff.getRole().getName())) {
                redirectAttributes.addFlashAttribute("errorMessage", "Người được chọn không phải là nhân viên kho.");
                return "redirect:/manager/inventorycheck/create";
            }

            // 3. Get Manager (logged in user)
            String managerEmail = authentication.getName();
            User manager = userRepo.findByEmail(managerEmail).orElse(null);
            if (manager == null) {
                redirectAttributes.addFlashAttribute("errorMessage", "Không thể xác thực thông tin Quản lý.");
                return "redirect:/manager/inventorycheck/create";
            }

            // 4. Generate unique check code (ICK-YYYYMMDD-XXXXXX)
            String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
            String checkCode = "ICK-" + dateStr + "-" + String.format("%05d", new Random().nextInt(100000));

            // 5. Create InventoryCheck
            InventoryCheck check = InventoryCheck.builder()
                    .code(checkCode)
                    .sku(sku)
                    .createdBy(manager)
                    .assignedStaff(staff)
                    .systemQty(sku.getStockQuantity())
                    .defectiveQty(0)
                    .status(InventoryCheck.CheckStatus.PENDING)
                    .notes(notes)
                    .referenceSoCode(referenceSoCode)
                    .createdAt(LocalDateTime.now())
                    .build();

            inventoryCheckRepo.save(check);

            redirectAttributes.addFlashAttribute("successMessage", "Tạo phiếu kiểm kê thành công với mã: " + checkCode);
            return "redirect:/manager/inventorycheck/create";

        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Đã xảy ra lỗi hệ thống khi tạo phiếu: " + e.getMessage());
            return "redirect:/manager/inventorycheck/create";
        }
    }
}
