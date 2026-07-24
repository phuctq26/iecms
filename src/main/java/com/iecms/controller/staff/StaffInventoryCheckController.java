package com.iecms.controller.staff;

import com.iecms.entity.InventoryCheck;
import com.iecms.entity.InventoryItem;
import com.iecms.entity.Location;
import com.iecms.entity.User;
import com.iecms.repository.InventoryCheckRepository;
import com.iecms.repository.InventoryItemRepository;
import com.iecms.repository.UserRepository;
import com.iecms.service.InventoryCheckService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/staff/inventorycheck")
@RequiredArgsConstructor
public class StaffInventoryCheckController {

    private final InventoryCheckService staffCheckService;
    private final InventoryCheckRepository checkRepo;
    private final InventoryItemRepository itemRepo;
    private final UserRepository userRepository;

    @GetMapping("/counting")
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public String showCountingDashboard(
            @RequestParam(value = "code", required = false) String code,
            Authentication authentication,
            Model model) {

        if (authentication == null) {
            return "redirect:/login";
        }

        String email = authentication.getName();
        User currentUser = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + email));

        // 1. Tải danh sách các phiếu kiểm đang hoạt động được giao cho user
        List<InventoryCheck> activeChecks = staffCheckService.getActiveChecksForStaff(currentUser);
        model.addAttribute("activeChecks", activeChecks);
        model.addAttribute("currentUser", currentUser);
        model.addAttribute("activePage", "staff-inventory-counting");
        model.addAttribute("pageTitle", "Đợt kiểm kê cần kiểm");

        // 2. Tải phiếu kiểm được chọn nếu có
        if (code != null && !code.trim().isEmpty()) {
            InventoryCheck selectedCheck = checkRepo.findByCodeWithStaff(code.trim()).orElse(null);

            if (selectedCheck != null && (selectedCheck.getAssignedStaff() == null
                    || selectedCheck.getAssignedStaff().getId() == currentUser.getId())) {

                // Tải chi tiết các dòng hàng (items)
                List<InventoryItem> items = itemRepo.findByInventoryCheckIdWithDetails(selectedCheck.getId());

                // Sắp xếp các SKU theo phân cấp vị trí để nhân viên dễ đếm tuần tự
                items.sort(java.util.Comparator.comparing(
                        InventoryItem::getLocationPath,
                        java.util.Comparator.nullsLast(String::compareTo)));

                // Gom nhóm 2 tầng: Dãy (outer) -> Kệ/Tầng/Ngăn (inner) -> Danh sách SKU
                // Dùng vòng lặp for thay cho stream groupingBy lồng nhau
                Map<String, Map<String, List<InventoryItem>>> itemsByAisleMap = new LinkedHashMap<>();
                for (InventoryItem item : items) {
                    String aislePath = item.getAislePath();
                    String shelfBinPath = item.getShelfBinPath();

                    // Nếu chưa có key Dãy thì tạo mới
                    if (!itemsByAisleMap.containsKey(aislePath)) {
                        itemsByAisleMap.put(aislePath, new LinkedHashMap<>());
                    }
                    Map<String, List<InventoryItem>> innerMap = itemsByAisleMap.get(aislePath);

                    // Nếu chưa có key Kệ/Tầng/Ngăn thì tạo mới
                    if (!innerMap.containsKey(shelfBinPath)) {
                        innerMap.put(shelfBinPath, new ArrayList<>());
                    }
                    innerMap.get(shelfBinPath).add(item);
                }

                // Kiểm tra xem toàn bộ items đã được đếm xong chưa
                boolean allCounted = true;
                for (InventoryItem item : items) {
                    if (item.getActualQty() == null) {
                        allCounted = false;
                        break;
                    }
                }

                model.addAttribute("selectedCheck", selectedCheck);
                model.addAttribute("items", items);
                model.addAttribute("itemsByAisleMap", itemsByAisleMap);
                model.addAttribute("allCounted", allCounted);
            } else {
                model.addAttribute("errorMessage",
                        "Không tìm thấy phiếu kiểm kê được giao cho bạn hoặc chưa được gán: " + code);
            }
        }

        return "staff/inventorycheck/counting";
    }

    @PostMapping("/api/save-draft")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> saveDraft(
            @RequestBody com.iecms.dto.SaveDraftRequest request,
            Authentication authentication) {

        Map<String, Object> response = new HashMap<>();
        try {
            if (authentication == null) {
                response.put("success", false);
                response.put("message", "Chưa đăng nhập.");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            User user = userRepository.findByEmail(authentication.getName()).orElseThrow();
            staffCheckService.saveDraftCounts(request.getCode(), request.getCounts(), user);
            response.put("success", true);
            response.put("message", "Lưu nháp số liệu kiểm kê thành công.");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/api/claim-check")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> claimCheck(
            @RequestBody Map<String, String> request,
            Authentication authentication) {

        Map<String, Object> response = new HashMap<>();
        try {
            if (authentication == null) {
                response.put("success", false);
                response.put("message", "Chưa đăng nhập.");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }
            User user = userRepository.findByEmail(authentication.getName()).orElseThrow();
            String code = request.get("code");
            staffCheckService.claimCheck(code, user);
            response.put("success", true);
            response.put("message", "Nhận đơn kiểm kê thành công.");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/submit-report")
    public String submitReport(
            @RequestParam("code") String code,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {
        try {
            if (authentication == null) {
                return "redirect:/login";
            }
            User user = userRepository.findByEmail(authentication.getName()).orElseThrow();
            staffCheckService.submitCheckReport(code, user);
            redirectAttributes.addFlashAttribute("successMessage", "Gửi báo cáo kiểm kê thành công cho phiếu " + code);
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể gửi báo cáo: " + e.getMessage());
        }
        return "redirect:/staff/cycle-counts/detail?code=" + code;
    }
}
