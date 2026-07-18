package com.iecms.controller.staff;

import com.iecms.dto.SODetail;
import com.iecms.dto.SOPickingForm;
import com.iecms.dto.SOTaskPoolDTO;
import com.iecms.entity.SalesOrder;
import com.iecms.entity.User;
import com.iecms.repository.UserRepository;
import com.iecms.service.SOService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/staff/sale-orders")
@RequiredArgsConstructor
public class StaffSOController {

    private final SOService soService;
    private final UserRepository userRepository;

    private static final int PAGE_SIZE = 10;

    @GetMapping
    public String showSOList(Authentication authentication, Model model, @RequestParam(defaultValue = "0") int page){
        var userMail = authentication.getName();
        User staff = userRepository.findByEmail(userMail).orElseThrow();

        Page<SalesOrder> poPage = soService.getSOByPickedByIdPaged(staff.getId(), page, PAGE_SIZE);

        model.addAttribute("activePage", "staff-so-list");
        model.addAttribute("pageTitle", "Danh sách SO của tôi");
        model.addAttribute("salesOrders", poPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", poPage.getTotalPages());
        model.addAttribute("totalItems", poPage.getTotalElements());

        return "staff/so/staff_so_all";
    }

    @GetMapping("/search")
    public String filterSO(Model model, Authentication authentication,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(required = false) String searchQuery,
                           @RequestParam(required = false) String statusFilter,
                           @RequestParam(value = "dateRange", required = false) String dateRange
    ){
        LocalDate startDate = null;
        LocalDate endDate = null;

        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("d/M/yyyy");
        if (dateRange != null && !dateRange.trim().isEmpty()) {
            if (dateRange.contains(" đến ")) {
                String[] dates = dateRange.split(" đến ");
                startDate = LocalDate.parse(dates[0].trim(), formatter);
                endDate = LocalDate.parse(dates[1].trim(), formatter);
            } else {
                startDate = LocalDate.parse(dateRange.trim(), formatter);
                endDate = startDate;
            }
        }

        var userMail = authentication.getName();
        User staff = userRepository.findByEmail(userMail).orElseThrow();
        Page<SalesOrder> soPage = soService.getSOFilteredWithPickedById(searchQuery, statusFilter, startDate, endDate, staff.getId(), page, PAGE_SIZE);

        model.addAttribute("pageTitle", "Danh sách SO của tôi");
        model.addAttribute("salesOrders", soPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", soPage.getTotalPages());
        model.addAttribute("totalItems", soPage.getTotalElements());

        model.addAttribute("searchQuery", searchQuery);
        model.addAttribute("statusFilter", statusFilter);
        model.addAttribute("dateRange", dateRange);
        model.addAttribute("isFiltered", true);

        return "staff/so/staff_so_all";
    }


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
            String pickedBy = currentUser.getFullName()+"("+currentUser.getEmail()+")";
            if (!pickedBy.equals(soDetail.getPickedByEmail())) {
                model.addAttribute("errorMessage", "Bạn không có quyền xem đơn hàng này.");
                model.addAttribute("activePage", "staff-so-picking");
                model.addAttribute("pageTitle", "Lỗi truy cập");
                return "staff/so/detail";
            }

            model.addAttribute("soDetail", soDetail);
            model.addAttribute("activePage", "staff-so-list");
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
                
                // Override with submitted form values on validation failure
                if (model.containsAttribute("submittedForm")) {
                    SOPickingForm submittedForm = (SOPickingForm) model.asMap().get("submittedForm");
                    if (submittedForm != null && submittedForm.getItems() != null) {
                        Map<String, SOPickingForm.PickingItem> submittedItemMap = submittedForm.getItems().stream()
                                .collect(Collectors.toMap(SOPickingForm.PickingItem::getSkuCode, i -> i));
                        for (SODetail.Item item : selectedSO.getItems()) {
                            SOPickingForm.PickingItem subItem = submittedItemMap.get(item.getSkuCode());
                            if (subItem != null) {
                                item.setPickedQty(subItem.getPickedQty());
                                item.setNote(subItem.getNote());
                            }
                        }
                    }
                }
                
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
            redirectAttributes.addFlashAttribute("submittedForm", form);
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

    @GetMapping("/print-delivery")
    public String printDelivery(
            @RequestParam("soCode") String soCode,
            Authentication authentication,
            Model model) {

        SODetail selectedSO = soService.getSODetail(soCode.trim());

        // Chỉ đơn hàng đã hoàn tất (COMPLETED) mới được in phiếu xuất kho chính thức
        if (!SalesOrder.SoStatus.COMPLETED.name().equals(selectedSO.getStatus())) {
            throw new IllegalStateException("Phiếu xuất kho chỉ có thể in khi đơn hàng đã hoàn thành.");
        }

        model.addAttribute("soDetail", selectedSO);
        return "staff/so/print_delivery";
    }

}
