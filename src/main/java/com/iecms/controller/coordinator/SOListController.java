package com.iecms.controller.coordinator;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.SalesOrder;
import com.iecms.entity.User;
import com.iecms.service.SOService;
import com.iecms.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Controller
@RequestMapping("/coordinator/sales-orders")
@RequiredArgsConstructor
public class SOListController {
    private final SOService soService;
    private final UserService userService;

    private static final int PAGE_SIZE = 10;

    @GetMapping
    public String showSOList(Model model, Principal principal, @RequestParam(defaultValue = "0") int page){
        if (principal == null)
            throw new RuntimeException();

        User user = userService.getUserByEmail(principal.getName());
        Page<SalesOrder> soPage = soService.getSOByCreatedByIdPaged(user.getId(), page, PAGE_SIZE);

        model.addAttribute("pageTitle", "Danh sách SO của tôi");
        model.addAttribute("salesOrders", soPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", soPage.getTotalPages());
        model.addAttribute("totalItems", soPage.getTotalElements());

        return "coordinator/coordinator_so_all";
    }

    @GetMapping("/search")
    public String filterSO(Model model, Principal principal,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(required = false) String searchQuery,
                           @RequestParam(required = false) String statusFilter,
                           @RequestParam(value = "dateRange", required = false) String dateRange
    ) {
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

        User user = userService.getUserByEmail(principal.getName());
        Page<SalesOrder> soPage = soService.getSOFilteredWithCreatedById(searchQuery, statusFilter, startDate, endDate, user.getId(), page, PAGE_SIZE);

        model.addAttribute("pageTitle", "Danh sách SO của tôi");
        model.addAttribute("salesOrders", soPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", soPage.getTotalPages());
        model.addAttribute("totalItems", soPage.getTotalElements());

        model.addAttribute("searchQuery", searchQuery);
        model.addAttribute("statusFilter", statusFilter);
        model.addAttribute("dateRange", dateRange);
        model.addAttribute("isFiltered", true);

        return "coordinator/coordinator_so_all";
    }

    @GetMapping("/detail")
    public String getSODetail(@RequestParam("soCode") String soCode, Model model) {
        model.addAttribute("pageTitle", "Chi tiết Sales Order: " + soCode);
        model.addAttribute("soDetail", soService.getSODetail(soCode));

        return "coordinator/coordinator_so_detail";
    }

    @PostMapping("/cancel")
    public String cancelSO(@RequestParam("soCode") String soCode, RedirectAttributes redirectAttributes) {
        var so = soService.getSOByCode(soCode);

        if (so.getStatus() == SalesOrder.SoStatus.PENDING) {
            soService.cancelSO(soCode);
            redirectAttributes.addFlashAttribute("successMessage", "Đã hủy đơn hàng thành công.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể hủy đơn hàng do trạng thái đã thay đổi.");
        }

        return "redirect:/coordinator/sales-orders/detail?soCode=" + soCode;
    }
}
