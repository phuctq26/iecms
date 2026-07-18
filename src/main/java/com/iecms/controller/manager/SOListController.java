package com.iecms.controller.manager;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.SalesOrder;
import com.iecms.service.SOService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

@Controller("manager_sale-orders")
@RequestMapping("/manager/sales-orders")
@RequiredArgsConstructor
public class SOListController {
    private final SOService soService;

    private static final int PAGE_SIZE = 10;


    @GetMapping
    public String showPOList(Model model, @RequestParam(defaultValue = "0") int page) {

        Page<SalesOrder> soPage = soService.getAllSOPaged(page, PAGE_SIZE);
        System.out.println(soPage.getTotalPages());

        model.addAttribute("pageTitle", "Tất cả Sales Orders");
        model.addAttribute("salesOrders", soPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", soPage.getTotalPages());
        model.addAttribute("totalItems", soPage.getTotalElements());

        return "manager/manager_so_all";
    }

    @GetMapping("/search")
    public String filterSO(Model model,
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

        Page<SalesOrder> soPage = soService.getAllSOFiltered(searchQuery, statusFilter, startDate, endDate, page, PAGE_SIZE);

        model.addAttribute("pageTitle", "Tất cả Sales Orders");
        model.addAttribute("salesOrders", soPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", soPage.getTotalPages());
        model.addAttribute("totalItems", soPage.getTotalElements());

        model.addAttribute("searchQuery", searchQuery);
        model.addAttribute("statusFilter", statusFilter);
        model.addAttribute("dateRange", dateRange);
        model.addAttribute("isFiltered", true);

        return "manager/manager_so_all";
    }

    @GetMapping("/pending")
    public String showPendingPOList(Model model, @RequestParam(defaultValue = "0") int page) {
        Page<SalesOrder> soPage = soService.getAllSOFiltered(null, "PENDING", null, null, page, Integer.MAX_VALUE);

        model.addAttribute("pageTitle", "Sales Orders chờ duyệt");
        model.addAttribute("salesOrders", soPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", soPage.getTotalPages());
        model.addAttribute("totalItems", soPage.getTotalElements());

        return "manager/manager_so_pending";
    }

    @GetMapping("/detail")
    public String getSODetail(@RequestParam("soCode") String soCode, Model model) {
        model.addAttribute("pageTitle", "Chi tiết Sales Order: " + soCode);
        model.addAttribute("soDetail", soService.getSODetail(soCode));

        return "manager/manager_so_detail";
    }

    @PostMapping("/approve")
    public String approvePO(@RequestParam("soCode") String soCode, RedirectAttributes redirectAttributes
                            //@RequestParam("assignedStaffId") int staffId
    ) {
        var so = soService.getSOByCode(soCode);
        if (so.getStatus() == SalesOrder.SoStatus.CANCELED) {
            redirectAttributes.addFlashAttribute("errorMessage", "Thao tác không thành công do đơn hàng đã bị hủy.");
            return "redirect:/manager/sales-orders/detail?soCode=" + soCode;
        }

        if (so.getStatus() == SalesOrder.SoStatus.PENDING) {
            soService.approveSO(soCode, null);
            redirectAttributes.addFlashAttribute("successMessage", "Đã phê duyệt đơn hàng thành công.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Đơn hàng đã được xử lý trước đó.");
        }

        soService.approveSO(soCode, null);
        return "redirect:/manager/sales-orders/detail?soCode=" + soCode;
    }

    @PostMapping("/reject")
    public String rejectPO(@RequestParam("soCode") String soCode,
                           @RequestParam("rejectReason") String rejectReason,
                           RedirectAttributes redirectAttributes)
    {
        var so = soService.getSOByCode(soCode);
        if (so.getStatus() == SalesOrder.SoStatus.CANCELED) {
            redirectAttributes.addFlashAttribute("errorMessage", "Thao tác không thành công do đơn hàng đã bị hủy.");
            return "redirect:/manager/sales-orders/detail?soCode=" + soCode;
        }

        if (so.getStatus() == SalesOrder.SoStatus.PENDING) {
            soService.rejectSO(soCode, rejectReason);
            redirectAttributes.addFlashAttribute("successMessage", "Đã từ chối đơn hàng thành công.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Đơn hàng đã được xử lý trước đó.");
        }

        return "redirect:/manager/sales-orders/detail?soCode=" + soCode;
    }
}
