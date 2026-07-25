package com.iecms.controller.admin;

import com.iecms.entity.SystemAction;
import com.iecms.entity.SystemLog;
import com.iecms.entity.User;
import com.iecms.repository.PORepository;
import com.iecms.repository.SORepository;
import com.iecms.repository.RoleRepository;
import com.iecms.repository.UserRepository;
import com.iecms.service.SystemLogService;
import com.iecms.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class UserManagerController {
    private final UserService userService;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final SystemLogService systemLogService;
    private final PORepository poRepository;
    private final SORepository soRepository;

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
        org.springframework.data.domain.Page<User> userPage = userService.findFilteredUsers(keyword, role, isActive,
                page, size);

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
        // model.addAttribute("forceChangeCount",
        // userService.countForcePasswordChange());

        // Danh sách role cho dropdown filter — query thẳng bảng role (vài bản ghi,
        // không scan users)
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
    @GetMapping("/users/create-old-backup")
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

        com.iecms.dto.UserUpdate userDTO = new com.iecms.dto.UserUpdate();
        userDTO.setFullName(user.getFullName());
        userDTO.setEmail(user.getEmail());
        userDTO.setPhone(user.getPhone());
        if (user.getRole() != null) {
            userDTO.setRoleId(user.getRole().getId());
        }

        // Truyền dữ liệu ra View
        model.addAttribute("userDTO", userDTO);
        model.addAttribute("editId", id); // Biến này dùng để báo cho giao diện biết là đang ở chế độ Edit
        model.addAttribute("roles", roleRepository.findAll()); // Phải truyền list roles ra để đổ vào Select box
        model.addAttribute("activePage", "admin-users-list");
        model.addAttribute("targetUserRole", user.getRole() != null ? user.getRole().getName() : "");

        return "admin/admin_user_form";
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
        }

        ra.addFlashAttribute("successMessage",
                nowActive ? "Đã mở khóa tài khoản: " + user.getFullName()
                        : "Đã khóa tài khoản: " + user.getFullName());
        return "redirect:/admin/users";
    }

    // ============================================================
    // CẬP NHẬT TÀI KHOẢN (UPDATE)
    // ============================================================
    @PostMapping("/users/{id}/update")
    public String updateUser(@PathVariable int id,
            @Valid @ModelAttribute("userDTO") com.iecms.dto.UserUpdate userDTO,
            org.springframework.validation.BindingResult result,
            org.springframework.ui.Model model,
            RedirectAttributes ra,
                             Authentication authentication) {

        // Bắt lỗi validate: Trả lại màn hình form kèm lỗi màu đỏ
        if (result.hasErrors()) {
            model.addAttribute("editId", id);
            model.addAttribute("roles", roleRepository.findAll());
            model.addAttribute("activePage", "admin-users-list");
            return "admin/admin_user_form";
        }

        // 1. Tìm tài khoản cũ trong Database
        User existingUser = userService.findById(id).orElse(null);
        if (existingUser == null) {
            ra.addFlashAttribute("errorMessage", "Tài khoản không tồn tại.");
            return "redirect:/admin/users";
        }

        // 2. Kiểm tra trùng lặp số điện thoại
        if (userDTO.getPhone() != null && !userDTO.getPhone().isBlank()
                && !userDTO.getPhone().equals(existingUser.getPhone())
                && userService.existsByPhone(userDTO.getPhone())) {
            result.rejectValue("phone", "error.userDTO", "Số điện thoại này đã tồn tại trong hệ thống!");
            model.addAttribute("editId", id);
            model.addAttribute("roles", roleRepository.findAll());
            model.addAttribute("activePage", "admin-users-list");
            return "admin/admin_user_form";
        }

        // 3. Kiểm tra logic đổi role
        boolean isRoleChanged = userDTO.getRoleId() != null &&
                (existingUser.getRole() == null || existingUser.getRole().getId() != userDTO.getRoleId());

        if (isRoleChanged) {
            // Admin không được đổi role của chính mình và của admin khác
            if (existingUser.getRole() != null && "ADMIN".equals(existingUser.getRole().getName())) {
                ra.addFlashAttribute("errorMessage", "Không thể thay đổi vai trò của tài khoản Admin.");
                return "redirect:/admin/users";
            }

            boolean isManager = existingUser.getRole() != null && "MANAGER".equals(existingUser.getRole().getName());

            if (!isManager) {
                // Kiểm tra xem người dùng có nhiệm vụ đang dang dở không
                long activePos = poRepository.countActivePosByCreatorId(id, 
                    java.util.List.of(com.iecms.entity.PurchaseOrder.PoStatus.COMPLETED, com.iecms.entity.PurchaseOrder.PoStatus.REJECTED, com.iecms.entity.PurchaseOrder.PoStatus.CANCELED));
                long activeSosCreator = soRepository.countActiveSosByCreatorId(id, 
                    java.util.List.of(com.iecms.entity.SalesOrder.SoStatus.COMPLETED, com.iecms.entity.SalesOrder.SoStatus.REJECTED, com.iecms.entity.SalesOrder.SoStatus.CANCELED));
                long activeSosPicker = soRepository.countActiveSosByPickerId(id, 
                    java.util.List.of(com.iecms.entity.SalesOrder.SoStatus.PICKING, com.iecms.entity.SalesOrder.SoStatus.PICKED));

                if (activePos > 0 || activeSosCreator > 0 || activeSosPicker > 0) {
                    ra.addFlashAttribute("errorMessage", "Người dùng đang có nhiệm vụ chưa hoàn thành. Không thể đổi vai trò.");
                    return "redirect:/admin/users";
                }
            }

            // Cho phép đổi role
            existingUser.setRole(roleRepository.findById(userDTO.getRoleId()).orElse(existingUser.getRole()));
        }

        // 3. Cập nhật những trường khác
        existingUser.setFullName(userDTO.getFullName());
        existingUser.setPhone(userDTO.getPhone());

        // 3. Lưu đè lại vào Database
        userService.save(existingUser);

        // Ghi System Log cập nhật tài khoản
        try {
            User performedBy = userRepository.findByEmailWithRole(authentication.getName()).orElse(null);
            systemLogService.saveLog(SystemLog.builder()
                    .performedBy(performedBy)
                    .action(SystemAction.builder().name("USER_UPDATE").build())
                    .targetUser(existingUser.getEmail())
                    .detail(String.format("Admin %s đã cập nhật thông tin tài khoản: %s",
                            performedBy != null ? performedBy.getFullName() : authentication.getName(),
                            existingUser.getEmail()))
                    .isSuccess(true)
                    .build());
        } catch (Exception e) {
            // Bỏ qua lỗi ghi log
        }

        // 4. Trả về thông báo thành công và chuyển hướng về danh sách
        ra.addFlashAttribute("successMessage", "Cập nhật thông tin tài khoản thành công!");
        return "redirect:/admin/users";
    }
}
