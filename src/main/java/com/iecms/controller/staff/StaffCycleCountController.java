package com.iecms.controller.staff;

import com.iecms.entity.InventoryCheck;
import com.iecms.entity.User;
import com.iecms.repository.InventoryCheckRepository;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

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

        InventoryCheck.CheckStatus checkStatus = null;
        if (status != null && !status.isBlank()) {
            try {
                checkStatus = InventoryCheck.CheckStatus.valueOf(status);
            } catch (IllegalArgumentException ignored) {
            }
        }

        Page<InventoryCheck> checkPage = inventoryCheckRepo.searchChecksForStaff(
                staff.getId(), keyword, checkStatus, pageable);

        model.addAttribute("checkPage", checkPage);
        model.addAttribute("keyword", keyword);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("activePage", "staff-check-history");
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

        model.addAttribute("check", ic);
        model.addAttribute("activePage", "staff-check-history");
        model.addAttribute("pageTitle", "Chi tiết Phiếu Kiểm kê");

        return "staff/cycle-count/detail";
    }
}
