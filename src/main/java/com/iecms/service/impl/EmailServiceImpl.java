package com.iecms.service.impl;

import com.iecms.service.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.annotations.SecondaryRow;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailServiceImpl implements EmailService {
    private final JavaMailSender mailSender;
    @Override
    public void sendNewPasswordToEmail(String email, String newPassword) {
        String subject = "Khôi phục mật khẩu tài khoản - IECMS WMS";
        String content = "Xin chào,\n\n"
                + "Hệ thống đã ghi nhận yêu cầu khôi phục mật khẩu của bạn.\n"
                + "Mật khẩu mới của bạn là: " + newPassword + "\n\n"
                + "Vui lòng sử dụng mật khẩu mới này để đăng nhập trực tiếp vào hệ thống.\n"
                + "Chúng tôi khuyên bạn nên đổi lại mật khẩu cá nhân tại trang cá nhân sau khi đăng nhập thành công.\n\n"
                + "Trân trọng,\n"
                + "Ban quản trị IECMS WMS.";
        // Du phong, hien thi mat khau tai console
        System.out.println("\n==================================================");
        System.out.println("[EMAIL FALLBACK - IECMS WMS]");
        System.out.println("Gửi email tới : " + email);
        System.out.println("Mật khẩu mới  : " + newPassword);
        System.out.println("==================================================\n");

            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(email);
            message.setSubject(subject);
            message.setText(content);
            mailSender.send(message);
            log.info("Gửi email khôi phục mật khẩu thành công");
    }
}
