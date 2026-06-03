package com.iecms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ManagerController {
    @GetMapping("/manager/dashboard")
    public String managerPage(Model model) {
        model.addAttribute("activePage", "manager-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Kho & Vận hành");
        return "manager/manager_dashboard";
    }
}

