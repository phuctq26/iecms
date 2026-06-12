package com.iecms.controller.coordinator;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller("coordinator_dashboard")
@RequestMapping("/coordinator")
public class DashboardController {
    @GetMapping("/dashboard")
    public String coordinatorPage(Model model) {
        model.addAttribute("activePage", "coordinator-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Điều phối");
        return "coordinator/coordinator_dashboard";
    }
}
