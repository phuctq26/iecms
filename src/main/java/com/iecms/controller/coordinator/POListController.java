package com.iecms.controller.coordinator;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.User;
import com.iecms.service.POService;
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
@RequestMapping("/coordinator/purchase-orders")
@RequiredArgsConstructor
public class POListController {
    private final POService poService;
    private final UserService userService;
    private static final int PAGE_SIZE = 10;

    @GetMapping
    public String showPOList(Model model, Principal principal, @RequestParam(defaultValue = "0") int page) {
        if (principal == null)
            throw new RuntimeException();

        User user = userService.getUserByEmail(principal.getName());
        Page<PurchaseOrder> poPage = poService.getPOByCreatedByIdPaged(user.getId(), page, PAGE_SIZE);

        model.addAttribute("pageTitle", "Danh sách PO của tôi");
        model.addAttribute("purchaseOrders", poPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", poPage.getTotalPages());
        model.addAttribute("totalItems", poPage.getTotalElements());

        return "coordinator/coordinator_po_all";
    }

    @GetMapping("/search")
    public String filterPO(Model model, Principal principal,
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
        Page<PurchaseOrder> poPage = poService.getPOFilteredWithCreatedById(searchQuery, statusFilter, startDate, endDate, user.getId(), page, PAGE_SIZE);

        model.addAttribute("pageTitle", "Danh sách PO của tôi");
        model.addAttribute("purchaseOrders", poPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", poPage.getTotalPages());
        model.addAttribute("totalItems", poPage.getTotalElements());

        model.addAttribute("searchQuery", searchQuery);
        model.addAttribute("statusFilter", statusFilter);
        model.addAttribute("dateRange", dateRange);
        model.addAttribute("isFiltered", true);

        return "coordinator/coordinator_po_all";
    }

    @GetMapping("/detail")
    public String getPODetail(@RequestParam("poCode") String poCode, Model model) {
        model.addAttribute("pageTitle", "Chi tiết Purchase Order: " + poCode);
        model.addAttribute("poDetail", poService.getPurchaseOrderDetail(poCode));

        return "coordinator/coordinator_po_detail";
    }

    @PostMapping("/cancel")
    public String cancelPO(@RequestParam("poCode") String poCode, RedirectAttributes redirectAttributes) {
        var po = poService.getPOByCode(poCode);

        if (po.getStatus() == PurchaseOrder.PoStatus.PENDING) {
            poService.cancelPO(poCode);
            redirectAttributes.addFlashAttribute("successMessage", "Đã hủy đơn hàng thành công.");
        } else {
            redirectAttributes.addFlashAttribute("errorMessage", "Không thể hủy đơn hàng do trạng thái đã thay đổi.");
        }

        return "redirect:/coordinator/purchase-orders/detail?poCode=" + poCode;
    }
}
