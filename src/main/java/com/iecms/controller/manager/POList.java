package com.iecms.controller.manager;

import com.iecms.service.POService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller("manager_purchase-orders")
@RequestMapping("/manager")
@RequiredArgsConstructor
public class POList {

    private final POService poService;

    @GetMapping("/purchase-orders")
    public String showPOList(Model model) {
        model.addAttribute("pageTitle", "Tất cả Purchase Orders");

        return "manager/manager_po_all";
    }
}
