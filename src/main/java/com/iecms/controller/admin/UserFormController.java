package com.iecms.controller.admin;

import com.iecms.dto.UserCreate;
import com.iecms.entity.Role;
import com.iecms.service.RoleService;
import com.iecms.service.UserService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/admin/users")
public class UserFormController {

    private static final Logger log = LoggerFactory.getLogger(UserFormController.class);

    private final UserService userService;
    private final RoleService roleService;

    public UserFormController(UserService userService, RoleService roleService) {
        this.userService = userService;
        this.roleService = roleService;
    }

    @GetMapping("/create")
    public String showCreateForm(Model model) {
        log.info("Admin đang truy cập trang giao diện tạo mới tài khoản nhân viên.");

        model.addAttribute("userDTO", new UserCreate());

        List<Role> roles = roleService.getAllActiveRoles();
        model.addAttribute("roles", roles);
        model.addAttribute("activePage", "admin-users-create");

        model.addAttribute("pageTitle", "Tạo tài khoản nhân viên");
        return "admin/admin_user_form";
    }

    @PostMapping("/create")
    public String processCreateUser(@Valid @ModelAttribute("userDTO") UserCreate user,
                                    BindingResult bindingResult,
                                    Model model,
                                    RedirectAttributes redirectAttributes) {

        // Phòng thủ: Nếu Spring binding thất bại
        if (user == null) {
            model.addAttribute("errorMessage", "Lỗi khởi tạo dữ liệu. Vui lòng thử lại!");
            model.addAttribute("roles", roleService.getAllActiveRoles());
            model.addAttribute("activePage", "admin-users-create");
            model.addAttribute("userDTO", new UserCreate()); // Nạp lại DTO mới
            return "admin/admin_user_form";
        }

        log.info("Hệ thống xử lý yêu cầu tạo tài khoản mới cho Email: {}", user.getEmail());

        if (user.getEmail() != null && userService.existsByEmail(user.getEmail())) {
            bindingResult.rejectValue("email", "error.userDTO", "Email này đã tồn tại trong hệ thống!");
        }

        if (user.getPhone() != null && !user.getPhone().isBlank() && userService.existsByPhone(user.getPhone())) {
            bindingResult.rejectValue("phone", "error.userDTO", "Số điện thoại này đã tồn tại trong hệ thống!");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("roles", roleService.getAllActiveRoles());
            model.addAttribute("activePage", "admin-users-create");
            return "admin/admin_user_form";
        }

        try {
            userService.createNewInternalAccount(user);
            redirectAttributes.addFlashAttribute("successMessage", "Tạo mới tài khoản nhân viên thành công!");
            return "redirect:/admin/users";

        } catch (Exception e) {
            log.error("Lỗi hệ thống khi lưu database: ", e);
            model.addAttribute("errorMessage", "Đã xảy ra lỗi hệ thống trong quá trình lưu dữ liệu. Vui lòng thử lại!");
            model.addAttribute("roles",roleService.getAllActiveRoles());
            model.addAttribute("activePage", "admin-users-create");

            // Trả lại object user xuống View để người dùng không bị mất data vừa gõ
            model.addAttribute("userDTO", user);
            return "admin/admin_user_form";
        }
    }
}