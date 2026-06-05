package com.iecms.controller.admin;

import com.iecms.entity.SystemAction;
import com.iecms.entity.SystemLog;
import com.iecms.entity.User;
import com.iecms.repository.RoleRepository;
import com.iecms.repository.UserRepository;
import com.iecms.service.SystemLogService;
import com.iecms.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class UserManager {
    private final UserService userService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SystemLogService systemLogService;

    // ============================================================
    // USER LIST
    // ============================================================
    @GetMapping("/users")
    public String userList(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Model model) {

        Boolean isActive = null;
        if ("active".equalsIgnoreCase(status)) {
            isActive = true;
        } else if ("inactive".equalsIgnoreCase(status)) {
            isActive = false;
        }

        // Lấy danh sách đã được lọc và phân trang từ DB
        org.springframework.data.domain.Page<User> userPage = userService.findFilteredUsers(keyword, role, isActive, page, size);

        model.addAttribute("users", userPage.getContent());
        model.addAttribute("currentPage", page);
        model.addAttribute("totalPages", userPage.getTotalPages());
        model.addAttribute("keyword", keyword);
        model.addAttribute("roleFilter", role);
        model.addAttribute("statusFilter", status);

        // Thống kê tổng (luôn dựa trên toàn bộ DB)
        model.addAttribute("totalUsers", userService.countTotal());
        model.addAttribute("activeUsers", userService.countActive());
        model.addAttribute("inactiveUsers", userService.countInactive());
        model.addAttribute("forceChangeCount", userService.countForcePasswordChange());

        // Danh sách role cho dropdown filter — query thẳng bảng role (vài bản ghi, không scan users)
        model.addAttribute("allRoles", roleRepository.findAll());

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
    public String toggleUserStatus(@PathVariable int id, Authentication authentication, RedirectAttributes ra) {
        User user = userService.findById(id).orElse(null);
        if (user == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy tài khoản với ID: " + id);
            return "redirect:/admin/users";
        }
        boolean nowActive = !user.isActive();
        user.setActive(nowActive);
        userService.save(user);

        // Ghi System Log khoá/mở khoá tài khoản
        try {
            User performedBy = userRepository.findByEmailWithRole(authentication.getName()).orElse(null);
            systemLogService.saveLog(SystemLog.builder()
                    .performedBy(performedBy)
                    .action(SystemAction.builder().name("USER_STATUS_CHANGE").build())
                    .targetUser(user.getEmail())
                    .detail(String.format("Admin %s đã %s tài khoản: %s",
                            performedBy != null ? performedBy.getFullName() : authentication.getName(),
                            nowActive ? "mở khóa" : "khóa",
                            user.getEmail()))
                    .isSuccess(true)
                    .build());
        } catch (Exception e) {
            // bỏ qua lỗi log, không ảnh hưởng thành phần chính
        }

        ra.addFlashAttribute("successMessage",
                nowActive ? "Đã mở khóa tài khoản: " + user.getFullName()
                        : "Đã khóa tài khoản: " + user.getFullName());
        return "redirect:/admin/users";
    }

    // ============================================================
    // DELETE
    // ============================================================
    @PostMapping("/users/{id}/delete")
    public String deleteUser(@PathVariable int id, Authentication authentication, RedirectAttributes ra) {
        User targetUser = userService.findById(id).orElse(null);
        if (targetUser == null) {
            ra.addFlashAttribute("errorMessage", "Không tìm thấy tài khoản với ID: " + id);
            return "redirect:/admin/users";
        }
        String targetEmail = targetUser.getEmail();
        try {
            userService.deleteById(id);

            // Ghi log xóa thành công
            try {
                User performedBy = userRepository.findByEmailWithRole(authentication.getName()).orElse(null);
                systemLogService.saveLog(SystemLog.builder()
                        .performedBy(performedBy)
                        .action(SystemAction.builder().name("USER_DELETE").build())
                        .targetUser(targetEmail)
                        .detail(String.format("Admin %s đã xóa tài khoản: %s",
                                performedBy != null ? performedBy.getFullName() : authentication.getName(),
                                targetEmail))
                        .isSuccess(true)
                        .build());
            } catch (Exception logEx) { /* bỏ qua lỗi log */ }

            ra.addFlashAttribute("successMessage", "Xoà tài khoản thành công!");
        } catch (Exception e) {
            // Ghi log xóa thất bại
            try {
                User performedBy = userRepository.findByEmailWithRole(authentication.getName()).orElse(null);
                systemLogService.saveLog(SystemLog.builder()
                        .performedBy(performedBy)
                        .action(SystemAction.builder().name("USER_DELETE").build())
                        .targetUser(targetEmail)
                        .detail(String.format("Admin %s xóa tài khoản %s thất bại: %s",
                                performedBy != null ? performedBy.getFullName() : authentication.getName(),
                                targetEmail, e.getMessage()))
                        .isSuccess(false)
                        .build());
            } catch (Exception logEx) { /* bỏ qua lỗi log */ }
            ra.addFlashAttribute("errorMessage", "Không thể xoà tài khoản: " + e.getMessage());
        }
        return "redirect:/admin/users";
    }
}
