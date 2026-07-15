package com.iecms.controller.staff;

import com.iecms.dto.PODetail;
import com.iecms.dto.POReceivingForm;
import com.iecms.dto.POTaskPoolDTO;
import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.User;
import com.iecms.repository.UserRepository;
import com.iecms.service.POService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/staff/purchase-orders")
@RequiredArgsConstructor
public class StaffPOController {

    private final POService poService;
    private final UserRepository userRepository;

    private static final int PAGE_SIZE = 10;

    // ────────────────────────────────────────────────────────────────────────
    // Trang chi tiết PO dành cho Staff
    // ────────────────────────────────────────────────────────────────────────

    @GetMapping
    public String showPOList(Authentication authentication, Model model, @RequestParam(defaultValue = "0") int page) {
        var userMail = authentication.getName();
        User staff = userRepository.findByEmail(userMail).orElseThrow();

        Page<PurchaseOrder> poPage = poService.getPOByReceivedByIdPaged(staff.getId(), page, PAGE_SIZE);

        model.addAttribute("activePage", "staff-po-list");
        model.addAttribute("pageTitle", "Danh sách PO của tôi");
        model.addAttribute("purchaseOrders", poPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", poPage.getTotalPages());
        model.addAttribute("totalItems", poPage.getTotalElements());

        return "staff/po/staff_po_all";
    }

    @GetMapping("/search")
    public String filterPO(Model model, Authentication authentication,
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

        var userMail = authentication.getName();
        User staff = userRepository.findByEmail(userMail).orElseThrow();
        Page<PurchaseOrder> poPage = poService.getPOFilteredWithReceivedById(searchQuery, statusFilter, startDate, endDate, staff.getId(), page, PAGE_SIZE);

        model.addAttribute("pageTitle", "Danh sách PO của tôi");
        model.addAttribute("purchaseOrders", poPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", poPage.getTotalPages());
        model.addAttribute("totalItems", poPage.getTotalElements());

        model.addAttribute("searchQuery", searchQuery);
        model.addAttribute("statusFilter", statusFilter);
        model.addAttribute("dateRange", dateRange);
        model.addAttribute("isFiltered", true);

        return "staff/po/staff_po_all";
    }

    @GetMapping("/detail")
    public String showPODetail(
            @RequestParam("poCode") String poCode,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();
        User currentUser = userRepository.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));

        try {
            PODetail poDetail = poService.getPurchaseOrderDetail(poCode.trim());
            String receivedBy = currentUser.getFullName()+"("+currentUser.getEmail()+")";
            if (!receivedBy.equals(poDetail.getReceivedBy())) {
                model.addAttribute("errorMessage", "Bạn không có quyền xem đơn hàng này.");
                model.addAttribute("activePage", "staff-po-list");
                model.addAttribute("pageTitle", "Lỗi truy cập");
                return "staff/po/detail";
            }

            model.addAttribute("poDetail", poDetail);
            model.addAttribute("activePage", "staff-po-list");
            model.addAttribute("pageTitle", "Chi tiết đơn nhập kho: " + poCode);

        } catch (Exception e) {
            model.addAttribute("errorMessage", "Không tìm thấy đơn hàng: " + poCode);
            model.addAttribute("activePage", "staff-po-receiving");
            model.addAttribute("pageTitle", "Không tìm thấy đơn hàng");
        }

        return "staff/po/detail";
    }

    // ────────────────────────────────────────────────────────────────────────
    // Tiếp nhận PO (form kiểm đếm hàng)
    // ────────────────────────────────────────────────────────────────────────

    @GetMapping("/receiving")
    public String showReceivingPage(
            @RequestParam(value = "poCode", required = false) String poCode,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();
        model.addAttribute("activePage", "staff-po-receiving");
        model.addAttribute("pageTitle", "Tiếp nhận đơn hàng (PO)");

        // 1. Load selected PO form if poCode is provided (transitions status APPROVED
        // -> RECEIVING in DB)
        if (poCode != null && !poCode.trim().isEmpty()) {
            try {
                PODetail selectedPO = poService.openReceivingForm(poCode.trim(), username);
                
                // Override with submitted form values on validation failure
                if (model.containsAttribute("submittedForm")) {
                    POReceivingForm submittedForm = (POReceivingForm) model.asMap().get("submittedForm");
                    if (submittedForm != null && submittedForm.getItems() != null) {
                        Map<String, POReceivingForm.ReceivingItem> submittedItemMap = submittedForm.getItems().stream()
                                .collect(Collectors.toMap(POReceivingForm.ReceivingItem::getSkuCode, i -> i));
                        for (PODetail.Item item : selectedPO.getItems()) {
                            POReceivingForm.ReceivingItem subItem = submittedItemMap.get(item.getSkuCode());
                            if (subItem != null) {
                                item.setAcceptedQty(subItem.getActualQty());
                                item.setDefectiveQty(subItem.getDefectiveQty());
                                item.setNote(subItem.getNote());
                            }
                        }
                    }
                }
                
                model.addAttribute("selectedPO", selectedPO);

                // Prepare the form backing object for Thymeleaf
                POReceivingForm form = new POReceivingForm();
                form.setPoCode(selectedPO.getCode());
                model.addAttribute("receivingForm", form);

            } catch (IllegalArgumentException | IllegalStateException e) {
                model.addAttribute("errorMessage", e.getMessage());
            }
        }

        // 2. Load sidebar purchase orders after state transition
        List<POTaskPoolDTO> purchaseOrders = poService.getApprovedPOsForStaff(username);
        model.addAttribute("purchaseOrders", purchaseOrders);

        return "staff/po/receiving";
    }

    @PostMapping("/receiving/save")
    public String completeReceiving(
            @ModelAttribute("receivingForm") POReceivingForm form,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();

        try {
            PODetail result = poService.completePOReceiving(form, username);
            // Redirect về trang chi tiết PO của Staff, kèm flash message thành công
            redirectAttributes.addFlashAttribute("successMessage",
                    "Xác nhận nhập kho thành công! Vui lòng xếp hàng theo hướng dẫn bên dưới.");
            return "redirect:/staff/purchase-orders/detail?poCode=" + result.getCode();

        } catch (ObjectOptimisticLockingFailureException e) {
            redirectAttributes.addFlashAttribute("errorMessage",
                    "Tồn kho vừa bị thay đổi bởi giao dịch khác. Vui lòng xác nhận lại.");
            redirectAttributes.addFlashAttribute("submittedForm", form);
            return "redirect:/staff/purchase-orders/receiving?poCode=" + form.getPoCode();
        } catch (IllegalArgumentException | IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            redirectAttributes.addFlashAttribute("submittedForm", form);
            return "redirect:/staff/purchase-orders/receiving?poCode=" + form.getPoCode();
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi không xác định: " + e.getMessage());
            redirectAttributes.addFlashAttribute("submittedForm", form);
            return "redirect:/staff/purchase-orders/receiving?poCode=" + form.getPoCode();
        }
    }


    @GetMapping("/print-receipt")
    public String printReceipt(
            @RequestParam("poCode") String poCode,
            Authentication authentication,
            Model model) {

        PODetail selectedPO = poService.getPurchaseOrderDetail(poCode.trim());

        // Chỉ đơn hàng đã hoàn tất (COMPLETED) mới được in phiếu nhập kho chính thức
        if (!PurchaseOrder.PoStatus.COMPLETED.name().equals(selectedPO.getStatus())) {
            throw new IllegalStateException("Phiếu nhập kho chỉ có thể in khi đơn hàng đã hoàn thành.");
        }

        model.addAttribute("poDetail", selectedPO);
        return "staff/po/print_receipt";
    }

}
