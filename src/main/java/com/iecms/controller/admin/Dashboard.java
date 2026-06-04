package com.iecms.controller.admin;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller("admin_dashboard")
@RequestMapping("/admin")
@RequiredArgsConstructor
public class Dashboard {
    @GetMapping("/dashboard")
    public String adminPage(Model model) {
        model.addAttribute("activePage", "admin-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Quản trị");
        return "admin/admin_dashboard";
    }
}
