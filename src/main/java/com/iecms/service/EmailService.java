package com.iecms.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    public void sendOtpToEmail(String email, String otp) {
        String subject = "Mã xác thực khôi phục mật khẩu - IECMS WMS";
        String content = "Xin chào,\n\n"
                + "Bạn đã yêu cầu khôi phục mật khẩu tài khoản của mình.\n"
                + "Mã xác thực (OTP) của bạn là: " + otp + "\n\n"
                + "Mã này sẽ hết hạn trong vòng 5 phút.\n"
                + "Nếu bạn không yêu cầu khôi phục mật khẩu, vui lòng bỏ qua email này.\n\n"
                + "Trân trọng,\n"
                + "Ban quản trị IECMS WMS.";

        SimpleMailMessage message = new SimpleMailMessage();
        message.setTo(email);
        message.setSubject(subject);
        message.setText(content);
        mailSender.send(message);
        log.info("Gửi OTP khôi phục mật khẩu thành công tới: {}", email);
        log.info(String.format("Mã OTP cho tài khoản %s là %s", email, otp));
    }
}
