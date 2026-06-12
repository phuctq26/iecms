package com.iecms.controller.admin;

import com.iecms.entity.SystemLog;
import com.iecms.service.SystemLogService;
import com.iecms.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Controller("admin_dashboard")
@RequestMapping("/admin")
@RequiredArgsConstructor
public class DashboardController {

    private final UserService userService;
    private final SystemLogService systemLogService;

    @GetMapping("/dashboard")
    public String adminPage(Model model) {
        // ── Thống kê tài khoản ──────────────────────────────────────────────
        long totalUsers    = userService.countTotal();
        long activeUsers   = userService.countActive();
        long inactiveUsers = userService.countInactive();

        // ── Thống kê lượt truy cập hôm nay ─────────────────────────────────
        long todayLogins = systemLogService.countTodayLogins();

        // ── Thống kê số lượng theo từng Role ───────────────────────────────
        List<Object[]> rawRoleStats = userService.countGroupByRole();
        Map<String, Long> roleStats = new LinkedHashMap<>();
        for (Object[] row : rawRoleStats) {
            roleStats.put((String) row[0], (Long) row[1]);
        }

        // ── Các lượt đăng nhập gần đây (lấy 10 log mới nhất) ───────────────
        List<SystemLog> recentLogs = systemLogService.getRecentLogs(10);

        // ── Đưa vào Model ───────────────────────────────────────────────────
        model.addAttribute("activePage",    "admin-dashboard");
        model.addAttribute("pageTitle",     "Tổng quan Quản trị");
        model.addAttribute("totalUsers",    totalUsers);
        model.addAttribute("activeUsers",   activeUsers);
        model.addAttribute("inactiveUsers", inactiveUsers);
        model.addAttribute("todayLogins",   todayLogins);
        model.addAttribute("roleStats",     roleStats);
        model.addAttribute("recentLogs",    recentLogs);

        return "admin/admin_dashboard";
    }
}
