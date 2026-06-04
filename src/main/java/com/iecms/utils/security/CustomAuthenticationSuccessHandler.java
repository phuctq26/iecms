package com.iecms.utils.security;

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

        // ── Ghi log đăng nhập thành công ─────────────────────────────────
        Optional<User> userOpt = userRepository.findByEmail(email);
        SystemLog loginLog = SystemLog.builder()
                .performedBy(userOpt.orElse(null))
                .actionType("LOGIN")
                .targetUser(email)
                .detail("Đăng nhập thành công — Role: " + String.join(", ", roles))
                .isSuccess(true)
                .build();
        systemLogService.saveSystemLog(loginLog);

        // ── Redirect theo role ────────────────────────────────────────────
        if      (roles.contains("ADMIN"))       response.sendRedirect("/admin/dashboard");
        else if (roles.contains("MANAGER"))     response.sendRedirect("/manager/dashboard");
        else if (roles.contains("STAFF"))       response.sendRedirect("/staff/dashboard");
        else if (roles.contains("COORDINATOR")) response.sendRedirect("/coordinator/dashboard");
        else                                    response.sendRedirect("/");
    }
}
