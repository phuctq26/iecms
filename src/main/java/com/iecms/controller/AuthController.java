package com.iecms.controller;

import com.iecms.repository.UserRepository;
import com.iecms.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.Set;
@RequiredArgsConstructor
@Controller
public class AuthController {
    private final UserService userService;

    @GetMapping("/")
    public String rootPage(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated() && !(authentication instanceof AnonymousAuthenticationToken)) {
            Set<String> roles = AuthorityUtils.authorityListToSet(authentication.getAuthorities());
            if (roles.contains("ADMIN")) {
                return "redirect:/admin/dashboard";
            } else if (roles.contains("MANAGER")) {
                return "redirect:/manager/dashboard";
            } else if (roles.contains("STAFF")) {
                return "redirect:/staff/dashboard";
            } else if (roles.contains("COORDINATOR")) {
                return "redirect:/coordinator/dashboard";
            }
        }
        return "redirect:/login";
    }
    @GetMapping("/login")
    public String loginPage(Authentication auth){
        if(auth != null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)){
            Set<String> roles = AuthorityUtils.authorityListToSet(auth.getAuthorities());
            if (roles.contains("ADMIN")) {
                return "redirect:/admin/dashboard";
            } else if (roles.contains("MANAGER")) {
                return "redirect:/manager/dashboard";
            } else if (roles.contains("STAFF")) {
                return "redirect:/staff/dashboard";
            } else if (roles.contains("COORDINATOR")) {
                return "redirect:/coordinator/dashboard";
            }
        }
        return "login";
    }

    @PostMapping("/forgot-password")
    public String forgotPasswordPage(@RequestParam("email") String email){
        try{
            userService.processForgotPassword(email);
            return "redirect:/login?forgotSuccess=true";
        } catch (IllegalArgumentException e) {
            return "redirect:/login?forgotError=true";
        }
    }
}
