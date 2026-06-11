package com.iecms.controller.manager;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller("manager_dashboard")
@RequestMapping("/manager")
public class DashboardController {
    @GetMapping("dashboard")
    public String showDashboard(Model model) {
        model.addAttribute("activePage", "manager-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Kho & Vận hành");

        return "manager/manager_dashboard";
    }
}
