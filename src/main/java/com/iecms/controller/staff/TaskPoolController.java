package com.iecms.controller.staff;

import com.iecms.dto.PODetail;
import com.iecms.dto.POTaskPoolDTO;
import com.iecms.dto.SODetail;
import com.iecms.dto.SOTaskPoolDTO;
import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.SalesOrder;
import com.iecms.entity.InventoryCheck;
import com.iecms.repository.InventoryCheckRepository;
import com.iecms.repository.UserRepository;
import com.iecms.service.InventoryCheckService;
import com.iecms.service.POService;
import com.iecms.service.SOService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/staff")
@RequiredArgsConstructor
public class TaskPoolController {

    private final POService poService;
    private final SOService soService;
    private final InventoryCheckRepository inventoryCheckRepo;
    private final UserRepository userRepository;
    private final InventoryCheckService staffCheckService;

    @GetMapping("/task-pool")
    public String staffPage(
            @RequestParam(value = "poCode", required = false) String poCode,
            @RequestParam(value = "soCode", required = false) String soCode,
            @RequestParam(value = "checkCode", required = false) String checkCode,
            @RequestParam(value = "tab", required = false, defaultValue = "po") String tab,
            Authentication authentication,
            Model model) {

        String username = authentication.getName();
        model.addAttribute("activePage", "staff-task-pool");
        model.addAttribute("pageTitle", "Danh sách việc chung");
        model.addAttribute("currentTab", tab);

        // Load pools & counts
        List<POTaskPoolDTO> poPool = poService.getUnclaimedApprovedPOs();
        List<SOTaskPoolDTO> soPool = soService.getUnclaimedApprovedSOs();
        List<InventoryCheck> checkPool = inventoryCheckRepo
                .findAllPendingChecks(List.of(InventoryCheck.CheckStatus.PENDING));

        model.addAttribute("poPool", poPool);
        model.addAttribute("soPool", soPool);
        model.addAttribute("checkPool", checkPool);

        // KPI Counts
        model.addAttribute("pendingPoCount", poPool.size());
        model.addAttribute("pendingSoCount", soPool.size());
        model.addAttribute("pendingCheckCount", checkPool.size());

        // PO Detail preview
        if (poCode != null && !poCode.trim().isEmpty()) {
            try {
                PODetail poDetail = poService.getPurchaseOrderDetail(poCode.trim());
                if (poDetail != null && PurchaseOrder.PoStatus.APPROVED.name().equals(poDetail.getStatus())
                        && poDetail.getReceivedBy() == null) {
                    model.addAttribute("selectedPO", poDetail);
                } else {
                    model.addAttribute("errorMessage", "Đơn hàng này không còn ở trạng thái chờ nhận.");
                }
            } catch (Exception e) {
                model.addAttribute("errorMessage", "Không tìm thấy đơn hàng: " + poCode);
            }
        }

        // SO Detail preview
        if (soCode != null && !soCode.trim().isEmpty()) {
            try {
                SODetail soDetail = soService.getSODetail(soCode.trim());
                if (soDetail != null && SalesOrder.SoStatus.APPROVED.name().equals(soDetail.getStatus())
                        && soDetail.getPickedByEmail() == null) {
                    model.addAttribute("selectedSO", soDetail);
                } else {
                    model.addAttribute("errorMessage", "Đơn hàng này không còn ở trạng thái chờ nhận.");
                }
            } catch (Exception e) {
                model.addAttribute("errorMessage", "Không tìm thấy đơn hàng: " + soCode);
            }
        }

        // Inventory Check Detail preview
        if (checkCode != null && !checkCode.trim().isEmpty()) {
            try {
                InventoryCheck checkDetail = inventoryCheckRepo.findByCodeWithDetails(checkCode.trim()).orElse(null);
                if (checkDetail != null && InventoryCheck.CheckStatus.PENDING.equals(checkDetail.getStatus())
                        && checkDetail.getAssignedStaff() == null) {
                    model.addAttribute("selectedCheck", checkDetail);
                } else {
                    model.addAttribute("errorMessage", "Đợt kiểm kê này không còn ở trạng thái chờ nhận.");
                }
            } catch (Exception e) {
                model.addAttribute("errorMessage", "Không tìm thấy đợt kiểm kê: " + checkCode);
            }
        }

        return "staff/staff_task_pool";
    }

    // Claim PO from Task Pool
    @PostMapping("/purchase-orders/task-pool/claim")
    public String claimPO(
            @RequestParam("poCode") String poCode,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();
        try {
            poService.claimPO(poCode, username);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Bạn đã nhận đơn " + poCode + " thành công! Vui lòng tiến hành kiểm đếm hàng hóa.");
            return "redirect:/staff/purchase-orders/receiving?poCode=" + poCode;
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/staff/task-pool?tab=po";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi: " + e.getMessage());
            return "redirect:/staff/task-pool?tab=po";
        }
    }

    // Claim SO from task Pool
    @PostMapping("/sale-orders/task-pool/claim")
    public String claimSO(
            @RequestParam("soCode") String soCode,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();
        try {
            soService.claimSO(soCode, username);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Bạn đã nhận đơn " + soCode + " thành công! Vui lòng tiến hành bốc xếp hàng.");
            return "redirect:/staff/sale-orders/picking?soCode=" + soCode;
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/staff/task-pool?tab=so";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi: " + e.getMessage());
            return "redirect:/staff/task-pool?tab=so";
        }
    }

    @PostMapping("/inventory-checks/task-pool/claim")
    public String claimCheck(
            @RequestParam("checkCode") String checkCode,
            Authentication authentication,
            RedirectAttributes redirectAttributes) {

        String username = authentication.getName();
        try {
            com.iecms.entity.User user = userRepository.findByEmail(username).orElseThrow();
            staffCheckService.claimCheck(checkCode, user);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Bạn đã nhận đợt kiểm kê " + checkCode + " thành công! Vui lòng tiến hành kiểm đếm số lượng.");
            return "redirect:/staff/inventorycheck/counting?code=" + checkCode;
        } catch (IllegalStateException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
            return "redirect:/staff/task-pool?tab=check";
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi: " + e.getMessage());
            return "redirect:/staff/task-pool?tab=check";
        }
    }
}