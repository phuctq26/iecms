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
import java.util.List;
import java.util.Optional;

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
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepo.save(user);
        emailService.sendNewPasswordToEmail(email, newPassword);
    }

    @Override
    public List<User> findAll() {
        // JOIN FETCH role → chỉ 1 câu SQL, loại bỏ hoàn toàn N+1 query
        return userRepo.findAllWithRole();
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
    public long countTotal() {
        return userRepo.count();
    }

    @Override
    public long countActive() {
        return userRepo.countByIsActive(true);
    }

    @Override
    public long countInactive() {
        return userRepo.countByIsActive(false);
    }

    @Override
    public long countForcePasswordChange() {
        // DB tự đếm bằng SELECT COUNT, không load entity nào về Java
        return userRepo.countByForcePasswordChange(true);
    }

    @Override
    public java.util.List<Object[]> countGroupByRole() {
        return userRepo.countGroupByRole();
    }

    private String generateRandomPassword() {
        String characters = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#";
        SecureRandom random = new SecureRandom();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 8; i++) {
            sb.append(characters.charAt(random.nextInt(characters.length())));
        }
        return sb.toString();
    }
    @Override
    @Transactional
    public void updateProfile(String email, ProfileUpdateForm form) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại trong hệ thống"));
        user.setFullName(form.getFullName().trim());
        // Phone có thể null hoặc rỗng — chuẩn hóa về null để tránh lưu chuỗi rỗng
        String phone = form.getPhone();
        user.setPhone((phone != null && !phone.isBlank()) ? phone.trim() : null);
        // Không cần gọi userRepo.save() vì @Transactional + JPA dirty-checking tự commit
    }

    @Override
    @Transactional
    public void changePassword(String email, ChangePasswordForm form) {
        // [1] Tải user trước — fail-fast nếu email không tồn tại
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại trong hệ thống"));

        // [2] Xác minh mật khẩu hiện tại — luôn phải check trước các rule khác
        if (!passwordEncoder.matches(form.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác");
        }

        // [3] Mật khẩu mới không được trùng với mật khẩu cũ
        if (passwordEncoder.matches(form.getNewPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu mới không được trùng với mật khẩu hiện tại");
        }

        // [4] Xác nhận mật khẩu mới phải khớp (double-check phía server, client cũng validate)
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp với mật khẩu mới");
        }

        // [5] Encode & lưu — dirty-checking tự commit trong @Transactional
        user.setPasswordHash(passwordEncoder.encode(form.getNewPassword()));
    }

    @Override
    public org.springframework.data.domain.Page<User> findFilteredUsers(String keyword, String role, Boolean isActive, int page, int size) {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        return userRepo.findFilteredUsers(keyword, role, isActive, pageable);
    }

    @Override
    public boolean existsByEmail(String email) {
        // Kiểm tra xem email đã tồn tại trong DB chưa
        return userRepo.findByEmail(email).isPresent();
    }

    @Override
    @Transactional
    public void createNewInternalAccount(com.iecms.dto.UserCreate userDTO) {
        // 1. Tạo entity User mới
        User user = new User();
        user.setEmail(userDTO.getEmail());

        // 2. Mã hóa mật khẩu (Business Rule bắt buộc)
        user.setPasswordHash(passwordEncoder.encode(userDTO.getPassword()));

        user.setFullName(userDTO.getFullName());
        user.setPhone(userDTO.getPhone());

        // LƯU Ý: Vì DTO chỉ truyền lên roleId (Integer), bạn cần RoleRepository để lấy được Entity Role.
        // Tạm thời mình map ID cứng vào đối tượng Role (nếu Entity Role của bạn có hàm setId).
        // Chẩn nhất là bạn inject RoleRepository vào class này và gọi roleRepo.findById(userDTO.getRoleId()) nhé!
        com.iecms.entity.Role role = new com.iecms.entity.Role();
        role.setId(userDTO.getRoleId());
        user.setRole(role);

        // 4. Lưu xuống Database
        userRepo.save(user);
    }
}
