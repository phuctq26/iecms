package com.iecms.controller.manager;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.User;
import com.iecms.service.POService;
import com.iecms.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.stream.Collectors;

@Controller("manager_purchase-orders")
@RequestMapping("/manager/purchase-orders")
@RequiredArgsConstructor
public class POListController {

    private final POService poService;
    private final UserService userService;
    private static final int PAGE_SIZE = 10;

    @GetMapping
    public String showPOList(Model model, @RequestParam(defaultValue = "0") int page) {
        model.addAttribute("pageTitle", "Tất cả Purchase Orders");

        Page<PurchaseOrder> poPage = poService.getPurchaseOrdersPaged(page, PAGE_SIZE);

        model.addAttribute("purchaseOrders", poPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", poPage.getTotalPages());
        model.addAttribute("totalItems", poPage.getTotalElements());

        return "manager/manager_po_all";
    }

    @GetMapping("/pending")
    public String showPendingPOList(Model model, @RequestParam(defaultValue = "0") int page) {
        Page<PurchaseOrder> poPage = poService.getPurchaseOrdersFiltered(null, "PENDING", null, null, page, Integer.MAX_VALUE);

        model.addAttribute("pageTitle", "Purchase Orders chờ duyệt");
        model.addAttribute("purchaseOrders", poPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", poPage.getTotalPages());
        model.addAttribute("totalItems", poPage.getTotalElements());

        return "manager/manager_po_pending";
    }

    @GetMapping("/search")
    public String filterPO(Model model,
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

        Page<PurchaseOrder> poPage = poService.getPurchaseOrdersFiltered(searchQuery, statusFilter, startDate, endDate, page, PAGE_SIZE);

        model.addAttribute("pageTitle", "Tất cả Purchase Orders");
        model.addAttribute("purchaseOrders", poPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", poPage.getTotalPages());
        model.addAttribute("totalItems", poPage.getTotalElements());

        model.addAttribute("searchQuery", searchQuery);
        model.addAttribute("statusFilter", statusFilter);
        model.addAttribute("dateRange", dateRange);
        model.addAttribute("isFiltered", true);

        return "manager/manager_po_all";
    }

    @GetMapping("/detail")
    public String getPODetail(@RequestParam("poCode") String poCode, Model model) {
        model.addAttribute("pageTitle", "Chi tiết Purchase Order: " + poCode);
        model.addAttribute("poDetail", poService.getPurchaseOrderDetail(poCode));

        return "manager/manager_po_detail";
    }

    @PostMapping("/approve")
    public String approvePO(@RequestParam("poCode") String poCode
                            //@RequestParam("assignedStaffId") int staffId
    ) {
        poService.approvePO(poCode, null);
        return "redirect:/manager/purchase-orders/detail?poCode=" + poCode;
    }

    @PostMapping("/reject")
    public String rejectPO(@RequestParam("poCode") String poCode, @RequestParam("rejectReason") String rejectReason) {
        poService.rejectPO(poCode, rejectReason);
        System.out.println(poCode + " " + rejectReason);
        return "redirect:/manager/purchase-orders/detail?poCode=" + poCode;
    }

    @GetMapping("/api/active-staffs")
    @ResponseBody
    public Map<Integer, String> getActiveStaffsForSelect() {
        return userService.getAllActiveStaffs().stream()
                .collect(Collectors.toMap(
                        User::getId,
                        staff -> staff.getFullName() + " (" + staff.getEmail() + ")"));
    }
}
