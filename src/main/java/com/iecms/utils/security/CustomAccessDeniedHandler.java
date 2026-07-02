package com.iecms.utils.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Set;

@Component
public class CustomAccessDeniedHandler implements AccessDeniedHandler {
    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException accessDeniedException) throws IOException, ServletException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if(auth != null) {
            Set<String> roles = AuthorityUtils.authorityListToSet(auth.getAuthorities());
            if (roles.contains("ADMIN")){
                response.sendRedirect("/admin/dashboard");
                return;
            }
            else if (roles.contains("MANAGER")){
                response.sendRedirect("/manager/dashboard");
                return;
            }
            else if (roles.contains("STAFF")){
                response.sendRedirect("/staff/task-pool");
                return;
            }
            else if (roles.contains("COORDINATOR")){
                response.sendRedirect("/coordinator/dashboard");
                return;
            }
        }
            response.sendRedirect("/login");

    }
}
