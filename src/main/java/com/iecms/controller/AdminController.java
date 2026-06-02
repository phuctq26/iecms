package com.iecms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin")
public class AdminController {
    @GetMapping("/dashboard")
    public String adminPage(Model model) {
        model.addAttribute("activePage", "admin-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Quản trị");
        return "admin/admin_dashboard";
    }

    @GetMapping("/system-log")
    public String showSystemLogPage(Model model){
        model.addAttribute("activePage", "admin-system-log");

        return "admin/admin_system_log";
    }
}

