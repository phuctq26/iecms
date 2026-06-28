package com.iecms.controller;

import com.iecms.service.UserService;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Set;

@Controller
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final com.iecms.service.OtpService otpService;

    @GetMapping("/")
    public String rootPage(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            Set<String> roles = AuthorityUtils.authorityListToSet(authentication.getAuthorities());
            if (roles.contains("ADMIN"))
                return "redirect:/admin/dashboard";
            if (roles.contains("MANAGER"))
                return "redirect:/manager/dashboard";
            if (roles.contains("STAFF"))
                return "redirect:/staff/dashboard";
            if (roles.contains("COORDINATOR"))
                return "redirect:/coordinator/dashboard";
        }
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage(Authentication auth) {
        if (auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            Set<String> roles = AuthorityUtils.authorityListToSet(auth.getAuthorities());
            if (roles.contains("ADMIN"))
                return "redirect:/admin/dashboard";
            if (roles.contains("MANAGER"))
                return "redirect:/manager/dashboard";
            if (roles.contains("STAFF"))
                return "redirect:/staff/dashboard";
            if (roles.contains("COORDINATOR"))
                return "redirect:/coordinator/dashboard";
        }
        return "login";
    }

    @PostMapping("/forgot-password")
    public String forgotPassword(@RequestParam("email") String email, HttpSession session) {
        try {
            userService.processForgotPassword(email);
            session.setAttribute("resetEmail", email);
            return "redirect:/verify-otp";
        } catch (IllegalArgumentException e) {
            return "redirect:/login?forgotError=true";
        }
    }

    @GetMapping("/verify-otp")
    public String verifyOtpPage(HttpSession session, Model model) {
        String email = (String) session.getAttribute("resetEmail");
        if (email == null || email.trim().isEmpty()) {
            return "redirect:/login";
        }
        model.addAttribute("email", email);
        return "verify-otp";
    }

    @PostMapping("/verify-otp")
    public String processVerifyOtp(@RequestParam("otp") String otp,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        String email = (String) session.getAttribute("resetEmail");
        if (email == null)
            return "redirect:/login";

        if (otpService.validateOtp(email, otp)) {
            String token = otpService.generateResetToken(email);
           // otpService.clearOtp(email);
            return "redirect:/reset-password?token=" + token;
        } else {
            redirectAttributes.addFlashAttribute("errorMsg", "Mã OTP không hợp lệ hoặc đã hết hạn.");
            return "redirect:/verify-otp";
        }
    }

    @GetMapping("/reset-password")
    public String resetPasswordPage(@RequestParam("token") String token, Model model, HttpSession session) {
        String email = (String) session.getAttribute("resetEmail");
        if (email == null || token == null) {
            return "redirect:/login";
        }
        model.addAttribute("email", email);
        model.addAttribute("token", token);
        return "reset-password";
    }

    @PostMapping("/reset-password")
    public String processResetPassword(@RequestParam("token") String token,
            @RequestParam("newPassword") String newPassword,
            @RequestParam("confirmPassword") String confirmPassword,
            HttpSession session,
            RedirectAttributes redirectAttributes) {
        String email = (String) session.getAttribute("resetEmail");

        if (email == null || token == null)
            return "redirect:/login";

        if (!newPassword.equals(confirmPassword)) {
            redirectAttributes.addFlashAttribute("errorMsg", "Mật khẩu xác nhận không khớp.");
            return "redirect:/reset-password?token=" + token;
        }

        try {
            userService.resetPasswordWithToken(email, token, newPassword);
            session.removeAttribute("resetEmail");
            redirectAttributes.addFlashAttribute("resetSuccess", "Đặt lại mật khẩu thành công. Vui lòng đăng nhập.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("errorMsg", e.getMessage());
            return "redirect:/reset-password?token=" + token;
        }
    }
}
