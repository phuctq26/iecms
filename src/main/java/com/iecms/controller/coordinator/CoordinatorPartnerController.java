package com.iecms.controller.coordinator;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/coordinator")
public class CoordinatorPartnerController {

    @GetMapping("/partners")
    public String showPartnersPage(Model model) {
        // Dòng này giúp menu bên trái (Sidebar) biết mục nào đang chọn để tô màu sáng lên
        model.addAttribute("activePage", "coordinator-so-partners");

        // Trỏ về đúng file giao diện coordinator_so_partners.html trong thư mục templates/coordinator/
        return "coordinator/coordinator_so_partners";
    }
}