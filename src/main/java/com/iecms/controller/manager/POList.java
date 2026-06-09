package com.iecms.controller.manager;

import com.iecms.entity.PurchaseOrder;
import com.iecms.service.POService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.List;

@Controller("manager_purchase-orders")
@RequestMapping("/manager")
@RequiredArgsConstructor
public class POList {

    private final POService poService;

    @GetMapping("/purchase-orders")
    public String showPOList(Model model) {
        model.addAttribute("pageTitle", "Tất cả Purchase Orders");

        List<PurchaseOrder> poList = poService.getAllPurchaseOrders();

        model.addAttribute("purchaseOrders", poList);

        return "manager/manager_po_all";
    }
}
