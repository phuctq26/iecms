package com.iecms.controller;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class StaffController {
    @GetMapping("staff/dashboard")
    public String staffPage(Model model) {
        model.addAttribute("activePage", "staff-dashboard");
        model.addAttribute("pageTitle", "Tác vụ cá nhân trong ca");
        return "staff/staff_dashboard";
    }
}

