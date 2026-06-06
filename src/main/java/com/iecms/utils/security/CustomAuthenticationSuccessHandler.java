package com.iecms.utils.security;

import com.iecms.entity.SystemAction;
import com.iecms.entity.SystemLog;
import com.iecms.entity.User;
import com.iecms.repository.UserRepository;
import com.iecms.service.SystemLogService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;
import java.util.Set;

@Component
@RequiredArgsConstructor
public class CustomAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    private final SystemLogService systemLogService;
    private final UserRepository userRepository;

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {

        String email = authentication.getName();
        Set<String> roles = AuthorityUtils.authorityListToSet(authentication.getAuthorities());

        try {
            Optional<User> userOpt = userRepository.findByEmailWithRole(email);
            String roleName = userOpt.map(u -> u.getRole().getName()).orElse("UNKNOWN");

            SystemLog loginLog = SystemLog.builder()
                    .performedBy(userOpt.orElse(null))
                    .action(SystemAction.builder().name("LOGIN").build()) // saveLog() sẽ tự resolve FK
                    .targetUser(email)
                    .detail(String.format("Người dùng %s (%s) đăng nhập thành công — Vai trò: %s",
                            userOpt.map(User::getFullName).orElse(email), email, roleName))
                    .isSuccess(true)
                    .build();

            // Dùng saveLog() của SystemLogService — tự tìm/tạo SystemAction trong DB
            systemLogService.saveLog(loginLog);

        } catch (Exception e) {
            System.err.println("Error saving successful login log: " + e.getMessage());
            e.printStackTrace();
        }

        // ── Redirect theo role ─────────────────────────────────────────────
        if      (roles.contains("ADMIN"))       response.sendRedirect("/admin/dashboard");
        else if (roles.contains("MANAGER"))     response.sendRedirect("/manager/dashboard");
        else if (roles.contains("STAFF"))       response.sendRedirect("/staff/dashboard");
        else if (roles.contains("COORDINATOR")) response.sendRedirect("/coordinator/dashboard");
        else                                    response.sendRedirect("/");
    }
}
