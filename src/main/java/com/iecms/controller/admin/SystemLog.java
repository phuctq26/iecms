package com.iecms.controller.admin;

import com.iecms.service.SystemLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/admin")
public class SystemLog {
    @Autowired
    private SystemLogService systemLogService;

    @GetMapping("/system-log")
    public String showSystemLogPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false, name = "type") String actionType,
            @RequestParam(required = false) String performedBy,
            Model model
    ) {
        model.addAttribute("activePage", "admin-system-log");

        var logPage = systemLogService.getFilteredSystemLogs(startDate, endDate, actionType, performedBy, page, size);

        model.addAttribute("logs", logPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", logPage.getTotalPages());

        return "admin/admin_system_log";
    }
}


