package com.iecms.controller.staff;

import com.iecms.entity.InventoryCheck;
import com.iecms.entity.InventoryItem;
import com.iecms.entity.User;
import com.iecms.repository.InventoryCheckRepository;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/staff/cycle-counts")
@RequiredArgsConstructor
public class StaffCycleCountController {

    private final InventoryCheckRepository inventoryCheckRepo;
    private final UserRepository userRepo;

    @GetMapping("/history")
    public String checkHistoryPage(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "startDate", required = false) String startDateStr,
            @RequestParam(value = "endDate", required = false) String endDateStr,
            @RequestParam(value = "page", defaultValue = "0") int page,
            Authentication authentication,
            Model model) {

        String email = authentication.getName();
        User staff = userRepo.findByEmail(email).orElse(null);
        if (staff == null) {
            model.addAttribute("errorMessage", "Không thể xác định thông tin nhân viên.");
            return "login";
        }

        int pageSize = 10;
        Pageable pageable = PageRequest.of(page, pageSize);

        List<InventoryCheck.CheckStatus> checkStatuses = List.of(
                InventoryCheck.CheckStatus.REVIEWING,
                InventoryCheck.CheckStatus.CANCELED,
                InventoryCheck.CheckStatus.COMPLETED);
        if (status != null && !status.isBlank()) {
            try {
                checkStatuses = List.of(InventoryCheck.CheckStatus.valueOf(status.trim()));
            } catch (IllegalArgumentException ignored) {
            }
        }

        InventoryCheck.CheckType checkType = null;
        if (type != null && !type.isBlank()) {
            try {
                checkType = InventoryCheck.CheckType.valueOf(type.trim());
            } catch (IllegalArgumentException ignored) {
            }
        }

        java.time.LocalDateTime startDate = null;
        if (startDateStr != null && !startDateStr.isBlank()) {
            try {
                startDate = java.time.LocalDate.parse(startDateStr.trim()).atStartOfDay();
            } catch (Exception ignored) {
            }
        }

        java.time.LocalDateTime endDate = null;
        if (endDateStr != null && !endDateStr.isBlank()) {
            try {
                endDate = java.time.LocalDate.parse(endDateStr.trim()).atTime(23, 59, 59);
            } catch (Exception ignored) {
            }
        }

        Page<InventoryCheck> checkPage = inventoryCheckRepo.searchChecksForStaff(
                staff.getId(), keyword, checkStatuses, checkType, startDate, endDate, pageable);

        model.addAttribute("checkPage", checkPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedType", type);
        model.addAttribute("startDate", startDateStr);
        model.addAttribute("endDate", endDateStr);
        model.addAttribute("activePage", "staff-inventory-history");
        model.addAttribute("pageTitle", "Lịch sử Kiểm kê Kho");

        return "staff/cycle-count/history";
    }

    @GetMapping("/detail")
    public String showCheckDetail(
            @RequestParam("code") String code,
            Authentication authentication,
            Model model,
            RedirectAttributes redirectAttributes) {

        String email = authentication.getName();
        User staff = userRepo.findByEmail(email).orElse(null);
        if (staff == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể xác định thông tin nhân viên.");
            return "redirect:/login";
        }

        InventoryCheck ic = inventoryCheckRepo.findByCodeWithDetails(code).orElse(null);

        if (ic == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Không tìm thấy phiếu kiểm kê: " + code);
            return "redirect:/staff/cycle-counts/history";
        }

        if (ic.getAssignedStaff() == null || ic.getAssignedStaff().getId() != staff.getId()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Bạn không có quyền truy cập phiếu kiểm kê này.");
            return "redirect:/staff/cycle-counts/history";
        }

        // Sắp xếp các SKU theo phân cấp vị trí để nhân viên dễ theo dõi
        List<InventoryItem> sortedItems = new java.util.ArrayList<>(ic.getItems());
        sortedItems.sort(java.util.Comparator.comparing(InventoryItem::getLocationPath,
                java.util.Comparator.nullsLast(String::compareTo)));

        model.addAttribute("check", ic);
        model.addAttribute("items", sortedItems);
        model.addAttribute("activePage", "staff-inventory-history");
        model.addAttribute("pageTitle", "Chi tiết Phiếu Kiểm kê");

        return "staff/cycle-count/detail";
    }
}
