package com.iecms.controller.coordinator;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller("coordinator_create_po")
@RequestMapping("/coordinator/purchase-orders/create")
@RequiredArgsConstructor
public class CreatePOController {
    @RequestMapping
    public String createPO(Model model) {
        model.addAttribute("pageTitle", "Tạo PO mới");

        return "coordinator/coordinator_po_create";
    }
}
