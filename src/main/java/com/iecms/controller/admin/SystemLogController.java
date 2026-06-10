package com.iecms.controller.admin;

import com.iecms.service.SystemLogService;
import com.iecms.repository.SystemActionRepository; // Nhớ import repository này
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Controller
@RequestMapping("/admin")
public class SystemLogController {
    @Autowired
    private SystemLogService systemLogService;

    @Autowired
    private SystemActionRepository systemActionRepository;

    @GetMapping("/system-log")
    public String showSystemLogPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(name = "actionTypes", required = false) List<String> actionTypes,
            @RequestParam(required = false) String performedBy,
            Model model
    ) {
        model.addAttribute("activePage", "admin-system-log");

        var logPage = systemLogService.getFilteredSystemLogs(startDate, endDate, actionTypes, performedBy, page, size);

        model.addAttribute("logs", logPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", logPage.getTotalPages());

        model.addAttribute("allActions", systemActionRepository.findAll());

        model.addAttribute("selectedActions", actionTypes);

        return "admin/admin_system_log";
    }
}