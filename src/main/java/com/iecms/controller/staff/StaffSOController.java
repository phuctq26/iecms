package com.iecms.controller.staff;

import com.iecms.dto.SODetail;
import com.iecms.dto.SOPickingForm;
import com.iecms.dto.SOTaskPoolDTO;
import com.iecms.entity.User;
import com.iecms.repository.UserRepository;
import com.iecms.service.SOService;
import lombok.RequiredArgsConstructor;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/staff/sale-orders")
@RequiredArgsConstructor
public class StaffSOController {

    private final SOService soService;
    private final UserRepository userRepository;

    @GetMapping("/detail")
    public String showSODetail(
            @RequestParam("soCode") String soCode,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();
        User currentUser = userRepository.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));

        try {
            SODetail soDetail = soService.getSODetail(soCode.trim());

            if (!currentUser.getEmail().equals(soDetail.getPickedByEmail())) {
                model.addAttribute("errorMessage", "Bạn không có quyền xem đơn hàng này.");
                model.addAttribute("activePage", "staff-so-picking");
                model.addAttribute("pageTitle", "Lỗi truy cập");
                return "staff/so/detail";
            }

            model.addAttribute("soDetail", soDetail);
            model.addAttribute("activePage", "staff-so-picking");
            model.addAttribute("pageTitle", "Chi tiết đơn xuất kho: " + soCode);

        } catch (Exception e) {
            model.addAttribute("errorMessage", "Không tìm thấy đơn hàng: " + soCode);
            model.addAttribute("activePage", "staff-so-picking");
            model.addAttribute("pageTitle", "Không tìm thấy đơn hàng");
        }

        return "staff/so/detail";
    }

    @GetMapping("/picking")
    public String showPickingPage(
            @RequestParam(value = "soCode", required = false) String soCode,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();
        model.addAttribute("activePage", "staff-so-picking");
        model.addAttribute("pageTitle", "Xuất hàng (SO)");

        if (soCode != null && !soCode.trim().isEmpty()) {
            try {
                SODetail selectedSO = soService.openPickingForm(soCode.trim(), username);
                model.addAttribute("selectedSO", selectedSO);

                SOPickingForm form = new SOPickingForm();
                form.setSoCode(selectedSO.getCode());
                model.addAttribute("pickingForm", form);

            } catch (IllegalArgumentException | IllegalStateException e) {
                model.addAttribute("errorMessage", e.getMessage());
            }
        }

        List<SOTaskPoolDTO> saleOrders = soService.getApprovedSOsForStaff(username);
        model.addAttribute("saleOrders", saleOrders);

        return "staff/so/picking";
    }

    @PostMapping("/picking/save")
    public String completePicking(
            @ModelAttribute("pickingForm") SOPickingForm form,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {
            soService.completeSOPicking(form, username);
            redirectAttributes.addFlashAttribute("successMessage", "Hoàn thành bốc hàng! Vui lòng chờ đơn vị vận chuyển.");
            return "redirect:/staff/sale-orders/picking?soCode=" + form.getSoCode();
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/staff/sale-orders/picking?soCode=" + form.getSoCode();
        }
    }

    @PostMapping("/picking/confirm-complete")
    public String confirmComplete(
            @RequestParam("soCode") String soCode,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {
            soService.confirmSOCompleted(soCode, username);
            redirectAttributes.addFlashAttribute("successMessage", "Xác nhận xuất hàng thành công!");
            return "redirect:/staff/sale-orders/detail?soCode=" + soCode;
        } catch (ObjectOptimisticLockingFailureException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Tồn kho vừa bị thay đổi bởi giao dịch khác. Vui lòng thử lại.");
            return "redirect:/staff/sale-orders/picking?soCode=" + soCode;
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/staff/sale-orders/picking?soCode=" + soCode;
        }
    }

}
