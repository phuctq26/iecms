package com.iecms.service.impl;

import com.iecms.dto.ChangePasswordForm;
import com.iecms.dto.ProfileUpdateForm;
import com.iecms.entity.User;
import com.iecms.repository.UserRepository;
import com.iecms.service.EmailService;
import com.iecms.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {
    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Override
    @Transactional
    public void processForgotPassword(String email) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại trong hệ thống"));

        String newPassword = generateRandomPassword();

        String encodePassword = passwordEncoder.encode(newPassword);
        user.setPasswordHash(encodePassword);
        userRepo.save(user);

        emailService.sendNewPasswordToEmail(email, newPassword);
    }

    @Override
    @Transactional
    public void updateProfile(String email, ProfileUpdateForm form) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại trong hệ thống"));
        user.setPhone((form.getPhone()!=null && !form.getPhone().isBlank())? form.getPhone().trim() : null);
        user.setFullName(form.getFullName().trim());
    }

    @Override
    @Transactional
    public void changePassword(String email, ChangePasswordForm form) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại trong hệ thống"));
        // Kiem tra xem mat khau hien tai da dung chua
        if(!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())){
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác");
        }
        //Kiem tra xem mat khau moi co trung mat khau hien tai khong
        if(passwordEncoder.matches(form.getNewPassword(), user.getPasswordHash())){
            throw new IllegalArgumentException("Mật khẩu mới không được trùng với mật khẩu hiện tại");
        }
        // Kiem tra xem mat khau moi va xac nhan mat khau co khop khong
        if(!form.getNewPassword().equals(form.getConfirmPassword())){
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp với mật khẩu mới");
        }
        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));

    }


    private String generateRandomPassword(){
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for(int i = 0; i < 8; i++){
            int index = random.nextInt(characters.length());
            sb.append(characters.charAt(index));
        }
        return sb.toString();
    }


}
