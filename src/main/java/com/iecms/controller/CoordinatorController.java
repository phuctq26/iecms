package com.iecms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class CoordinatorController {
    @GetMapping("/coordinator/dashboard")
    public String coordinatorPage(Model model) {
        model.addAttribute("activePage", "coordinator-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Điều phối");
        return "coordinator/coordinator_dashboard";
    }
}

