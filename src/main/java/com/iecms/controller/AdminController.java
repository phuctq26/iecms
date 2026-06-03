package com.iecms.controller;

import com.iecms.entity.Role;
import com.iecms.entity.User;
import com.iecms.repository.UserRepository;
import com.iecms.service.SystemLogService;
import com.iecms.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final SystemLogService systemLogService;

    // ============================================================
    // DASHBOARD
    // ============================================================
    @GetMapping("/dashboard")
    public String adminPage(Model model) {
        model.addAttribute("activePage", "admin-dashboard");
        model.addAttribute("pageTitle", "Tổng quan Quản trị");
        return "admin/admin_dashboard";
    }

    // ============================================================
    // USER LIST
    // ============================================================
    @GetMapping("/users")
    public String userList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            Model model) {

        // Lấy toàn bộ danh sách rồi filter trên server
        List<User> users = userService.findAll().stream()
                .filter(u -> keyword == null || keyword.isBlank()
                        || u.getFullName().toLowerCase().contains(keyword.toLowerCase())
                        || u.getEmail().toLowerCase().contains(keyword.toLowerCase()))
                .filter(u -> role == null || role.isBlank()
                        || u.getRole().getName().equalsIgnoreCase(role))
                .filter(u -> status == null || status.isBlank()
                        || (status.equals("active") && u.isActive())
                        || (status.equals("inactive") && !u.isActive()))
                .toList();

        model.addAttribute("users", users);
        model.addAttribute("keyword", keyword);
        model.addAttribute("roleFilter", role);
        model.addAttribute("statusFilter", status);

        // Thống kê tổng (luôn dựa trên toàn bộ DB)
        model.addAttribute("totalUsers", userService.countTotal());
        model.addAttribute("activeUsers", userService.countActive());
        model.addAttribute("inactiveUsers", userService.countInactive());
        model.addAttribute("forceChangeCount", userService.countForcePasswordChange());

        // Danh sách role cho dropdown filter
        model.addAttribute("allRoles", userRepository.findAll(Sort.by("id")).stream()
                .map(User::getRole)
                .distinct()
                .toList());

        model.addAttribute("activePage", "admin-users-list");
        model.addAttribute("pageTitle", "Danh sách Tài khoản");
        return "admin/admin_user_list";
    }

    // ============================================================
    // VIEW DETAIL
    // ============================================================
    @GetMapping("/users/{id}")
    public String userDetail(@PathVariable int id, Model model, RedirectAttributes ra) {
        User user = userService.findById(id).orElse(null);
        if (user == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy tài khoản với ID: " + id);
            return "redirect:/admin/users";
        }
        model.addAttribute("user", user);
        model.addAttribute("activePage", "admin-users-list");
        model.addAttribute("pageTitle", "Chi tiết Tài khoản");
        return "admin/admin_user_detail";
    }

    // ============================================================
    // CREATE FORM
    // ============================================================
    @GetMapping("/users/create")
    public String createUserForm(Model model) {
        model.addAttribute("activePage", "admin-users-create");
        model.addAttribute("pageTitle", "Tạo Tài khoản mới");
        return "admin/admin_user_create";
    }

    // ============================================================
    // EDIT FORM
    // ============================================================
    @GetMapping("/users/{id}/edit")
    public String editUserForm(@PathVariable int id, Model model, RedirectAttributes ra) {
        User user = userService.findById(id).orElse(null);
        if (user == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy tài khoản với ID: " + id);
            return "redirect:/admin/users";
        }
        model.addAttribute("user", user);
        model.addAttribute("activePage", "admin-users-list");
        model.addAttribute("pageTitle", "Chỉnh sửa Tài khoản");
        return "admin/admin_user_edit";
    }

    // ============================================================
    // TOGGLE STATUS (Khoá / Mở khoá)
    // ============================================================
    @PostMapping("/users/{id}/toggle-status")
    public String toggleUserStatus(@PathVariable int id, RedirectAttributes ra) {
        User user = userService.findById(id).orElse(null);
        if (user == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy tài khoản với ID: " + id);
            return "redirect:/admin/users";
        }
        boolean nowActive = !user.isActive();
        user.setActive(nowActive);
        userService.save(user);
        ra.addFlashAttribute("successMessage",
                nowActive ? "Đã mở khóa tài khoản: " + user.getFullName()
                        : "Đã khóa tài khoản: " + user.getFullName());
        return "redirect:/admin/users";
    }

    // ============================================================
    // DELETE
    // ============================================================
    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable int id, RedirectAttributes ra) {
        try {
            userService.deleteById(id);
            ra.addFlashAttribute("successMessage", "Xoá tài khoản thành công!");
        } catch (Exception e) {
            ra.addFlashAttribute("errorMessage", "Không thể xoá tài khoản: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }

    // ============================================================
    // SYSTEM LOG
    // ============================================================
    @GetMapping("/system-log")
    public String showSystemLogPage(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(required = false, name = "type") String actionType,
            @RequestParam(required = false) String performedBy,
            Model model) {
        model.addAttribute("activePage", "admin-system-log");

        var logPage = systemLogService.getFilteredSystemLogs(startDate, endDate, actionType, performedBy, page, size);

        model.addAttribute("logs", logPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", logPage.getTotalPages());

        return "admin/admin_system_log";
    }
}
