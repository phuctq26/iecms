package com.iecms.controller;

import com.iecms.entity.User;
import com.iecms.dto.ProfileUpdateForm;
import com.iecms.dto.ChangePasswordForm;
import com.iecms.repository.UserRepository;
import com.iecms.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class AccountController {

    private final UserService userService;
    private final UserRepository userRepo;


    // List ra thong tin profile cua user
    @GetMapping("/profile")
    public String showProfile(Authentication authentication, Model model) {
        User user = userRepo.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin người dùng"));

        ProfileUpdateForm form = new ProfileUpdateForm();
        form.setFullName(user.getFullName());
        form.setPhone(user.getPhone());

        model.addAttribute("profileForm", form);
        model.addAttribute("userProfile", user);
        model.addAttribute("userRole", user.getRole().getName());
        model.addAttribute("pageTitle", "Hồ sơ cá nhân");
        return "common/profile";
    }

    // Cap nhat thong tin user
    @PostMapping("/profile/update")
    public String updateProfile(@Valid @ModelAttribute("profileForm") ProfileUpdateForm form,
                                BindingResult bindingResult,
                                Authentication authentication,
                                Model model,
                                RedirectAttributes redirectAttributes) {

        if (bindingResult.hasErrors()) {
            User user = userRepo.findByEmail(authentication.getName())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin người dùng"));
            model.addAttribute("userProfile", user);
            model.addAttribute("userRole", user.getRole().getName());
            model.addAttribute("pageTitle", "Hồ sơ cá nhân");
            return "common/profile";
        }

        try {
            userService.updateProfile(authentication.getName(), form);
            redirectAttributes.addFlashAttribute("successMessage", "Cập nhật thông tin cá nhân thành công!");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Đã xảy ra lỗi hệ thống: " + e.getMessage());
        }
        return "redirect:/profile";
    }


    // Hien thi form doi mat khau
    @GetMapping("/change-password")
    public String showChangePassword(Authentication authentication,Model model) {
        User user = userRepo.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin người dùng"));
        model.addAttribute("passwordForm", new ChangePasswordForm());
        model.addAttribute("userRole", user.getRole().getName());
        model.addAttribute("pageTitle", "Đổi mật khẩu");
        return "common/change-password";
    }

    @PostMapping("/change-password")
    public String changePassword(@Valid @ModelAttribute("passwordForm") ChangePasswordForm form,
                                 BindingResult bindingResult,
                                 Authentication authentication,
                                 RedirectAttributes redirectAttributes, Model model) {

        if (bindingResult.hasErrors()) {
            User user = userRepo.findByEmail(authentication.getName())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin người dùng"));
            model.addAttribute("userRole", user.getRole().getName());
            model.addAttribute("pageTitle", "Đổi mật khẩu");
            return "common/change-password";
        }

        try {
            userService.changePassword(authentication.getName(), form);
            redirectAttributes.addFlashAttribute("successMessage", "Đổi mật khẩu thành công!");
        } catch (IllegalArgumentException e) {
            String errorMessage = e.getMessage();
            // Map loi nghiep vu
            if (errorMessage.contains("hiện tại không chính xác")) {
                bindingResult.rejectValue("currentPassword", "error.currentPassword", errorMessage);
            } else if (errorMessage.contains("không được trùng")) {
                bindingResult.rejectValue("newPassword", "error.newPassword", errorMessage);
            } else if (errorMessage.contains("không khớp")) {
                bindingResult.rejectValue("confirmPassword", "error.confirmPassword", errorMessage);
            } else {
                bindingResult.reject("globalError", errorMessage);
            }
            User user = userRepo.findByEmail(authentication.getName())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin người dùng"));
            model.addAttribute("userRole", user.getRole().getName());
            model.addAttribute("pageTitle", "Đổi mật khẩu");

            return "common/change-password";
        } catch (Exception e) {
            bindingResult.reject("globalError", "Đã xảy ra lỗi không xác định. Vui lòng thử lại!");
            User user = userRepo.findByEmail(authentication.getName())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy thông tin người dùng"));
            model.addAttribute("userRole", user.getRole().getName());
            model.addAttribute("pageTitle", "Đổi mật khẩu");
            return "common/change-password";
        }

        return "redirect:/change-password";
    }
}