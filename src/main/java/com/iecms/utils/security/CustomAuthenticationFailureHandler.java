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
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class CustomAuthenticationFailureHandler implements AuthenticationFailureHandler {

    private final SystemLogService systemLogService;
    private final UserRepository userRepository;

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException, ServletException {

        String email = request.getParameter("username");

        try {
            Optional<User> userOpt = userRepository.findByEmailWithRole(email);
            String detailMessage;
            if (exception instanceof DisabledException) {
                detailMessage = String.format("Đăng nhập thất bại: Tài khoản %s đang bị khóa", email);
            } else {
                detailMessage = String.format("Đăng nhập thất bại: Sai tên đăng nhập hoặc mật khẩu cho tài khoản %s",
                        email);
            }

            SystemLog loginLog = SystemLog.builder()
                    .performedBy(userOpt.orElse(null))
                    .action(SystemAction.builder().name("LOGIN").build())
                    .targetUser(email)
                    .detail(detailMessage)
                    .isSuccess(false)
                    .build();

            systemLogService.saveLog(loginLog);
        } catch (Exception e) {
            System.err.println("Error saving failed login log: " + e.getMessage());
            e.printStackTrace();
        }

        if (exception instanceof DisabledException) {
            response.sendRedirect("/login?disabled=true");
        } else {
            response.sendRedirect("/login?error=true");
        }
    }
}
