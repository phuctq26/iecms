package com.iecms.service.impl;

import com.iecms.entity.User;
import com.iecms.repository.RoleRepository;
import com.iecms.repository.UserRepository;
import com.iecms.service.EmailService;
import com.iecms.service.UserService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepo;
    private final RoleRepository roleRepo;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Override
    @Transactional
    public void createUser(User user, String roleName, String rawPassword) {
        if (userRepo.findByEmail(user.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email đã tồn tại trong hệ thống.");
        }
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(roleRepo.findByName(roleName).orElseThrow(() -> new IllegalArgumentException("Role không hợp lệ")));
        user.setActive(true);
        user.setForcePasswordChange(false);
        userRepo.save(user);
    }

    @Override
    @Transactional
    public void processForgotPassword(String email) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại trong hệ thống"));
        String newPassword = generateRandomPassword();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepo.save(user);
        emailService.sendNewPasswordToEmail(email, newPassword);
    }

    @Override
    public List<User> findAll() {
        return userRepo.findAll();
    }

    @Override
    public Optional<User> findById(int id) {
        return userRepo.findById(id);
    }

    @Override
    @Transactional
    public User save(User user) {
        return userRepo.save(user);
    }

    @Override
    @Transactional
    public void deleteById(int id) {
        userRepo.deleteById(id);
    }

    @Override
    public long countTotal() {
        return userRepo.count();
    }

    @Override
    public long countActive() {
        return userRepo.findAll().stream().filter(User::isActive).count();
    }

    @Override
    public long countInactive() {
        return userRepo.findAll().stream().filter(u -> !u.isActive()).count();
    }

    @Override
    public long countForcePasswordChange() {
        return userRepo.findAll().stream().filter(User::isForcePasswordChange).count();
    }

    private String generateRandomPassword() {
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#";
        java.security.SecureRandom random = new java.security.SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            sb.append(characters.charAt(random.nextInt(characters.length())));
        }
        return sb.toString();
    }

    @Override
    @Transactional
    public void updateProfile(String email, com.iecms.dto.ProfileUpdateForm form) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng"));
        user.setFullName(form.getFullName());
        user.setPhone(form.getPhone());
        userRepo.save(user);
    }

    @Override
    @Transactional
    public void changePassword(String email, com.iecms.dto.ChangePasswordForm form) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy người dùng"));

        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác");
        }
        if (form.getNewPassword().equals(form.getCurrentPassword())) {
            throw new IllegalArgumentException("Mật khẩu mới không được trùng với mật khẩu cũ");
        }
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new IllegalArgumentException("Xác nhận mật khẩu không khớp");
        }

        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
        userRepo.save(user);
    }
}
