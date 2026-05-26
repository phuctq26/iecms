package com.iecms.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Set;

@Controller
public class AuthController {
    @GetMapping("/")
    public String rootPage(Authentication authentication) {
        if (authentication != null && authentication.isAuthenticated()) {
            Set<String> roles = AuthorityUtils.authorityListToSet(authentication.getAuthorities());
            if (roles.contains("ROLE_ADMIN")) {
                return "redirect:/admin/dashboard";
            } else if (roles.contains("ROLE_MANAGER")) {
                return "redirect:/manager/dashboard";
            } else if (roles.contains("ROLE_STAFF")) {
                return "redirect:/staff/dashboard";
            } else if (roles.contains("ROLE_COORDINATOR")) {
                return "redirect:/coordinator/dashboard";
            }
        }
        return "redirect:/login";
    }
    @GetMapping("/login")
    public String loginPage(){
        return "login";
    }
}
