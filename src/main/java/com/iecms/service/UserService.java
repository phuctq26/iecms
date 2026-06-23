package com.iecms.service;

import com.iecms.dto.ChangePasswordForm;
import com.iecms.dto.ProfileUpdateForm;
import com.iecms.entity.Role;
import com.iecms.entity.SystemAction;
import com.iecms.entity.SystemLog;
import com.iecms.entity.User;
import com.iecms.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.util.*;
import java.util.Objects;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepo;
    private final RoleService roleService;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final SystemLogService systemLogService;
    private final OtpService otpService;

    @Transactional
    public void processForgotPassword(String email) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại trong hệ thống"));
                
        String otp = otpService.generateOtp(email);
        emailService.sendOtpToEmail(email, otp);
        
        String detail = String.format("Người dùng %s(%s) đã yêu cầu lấy mã OTP khôi phục mật khẩu",
                user.getFullName(),user.getEmail());
        SystemLog log = SystemLog.builder()
                .performedBy(user)
                .action(SystemAction.builder().name("RESET_PASSWORD_REQUEST").build())
                .targetUser(email)
                .detail(detail)
                .isSuccess(true)
                .build();

        systemLogService.saveLog(log);
    }

    @Transactional
    public void resetPasswordWithToken(String email, String token, String newPassword) {
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại trong hệ thống"));
                
        if (!otpService.validateResetToken(email, token)) {
            throw new IllegalArgumentException("Mã bảo mật không hợp lệ hoặc đã hết hạn");
        }
        
        // Cập nhật mật khẩu
        user.setPasswordHash(passwordEncoder.encode(user.getEmail() + newPassword));
        userRepo.save(user);
        
        // Xóa Token
        otpService.clearResetToken(email);
        
        String detail = String.format("Người dùng %s(%s) đã đặt lại mật khẩu thành công",
                user.getFullName(),user.getEmail());
        SystemLog log = SystemLog.builder()
                .performedBy(user)
                .action(SystemAction.builder().name("RESET_PASSWORD_SUCCESS").build())
                .targetUser(email)
                .detail(detail)
                .isSuccess(true)
                .build();

        systemLogService.saveLog(log);
    }

    public List<User> findAll() {
        return userRepo.findAllWithRole();
    }

    public Optional<User> findById(int id) {
        return userRepo.findById(id);
    }

    @Transactional
    public User save(User user) {
        return userRepo.save(user);
    }

    public long countTotal() {
        return userRepo.count();
    }

    public long countActive() {
        return userRepo.countByIsActive(true);
    }

    public long countInactive() {
        return userRepo.countByIsActive(false);
    }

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

    @Transactional
    public void updateProfile(String email, ProfileUpdateForm form) {
        // 1. Tìm user hoặc throw exception
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại trong hệ thống"));

        // 2. Chuẩn hóa dữ liệu đầu vào để tránh NullPointerException khi .trim()
        String newFullName = form.getFullName() != null ? form.getFullName().trim() : "";
        String newPhone = (form.getPhone() != null && !form.getPhone().isBlank()) ? form.getPhone().trim() : null;

        // 3. Sử dụng List để theo dõi các thay đổi (Tránh nối chuỗi thủ công rối rắm)
        List<String> changes = new ArrayList<>();
        String oldName = user.getFullName();

        if (!Objects.equals(user.getFullName(), newFullName)) {
            changes.add("đổi tên thành: " + newFullName);
            user.setFullName(newFullName);
        }

        if (!Objects.equals(user.getPhone(), newPhone)) {
            changes.add("đổi SĐT thành: " + (newPhone != null ? newPhone : "trống"));
            user.setPhone(newPhone);
        }

        // Nếu không có thay đổi gì thì kết thúc sớm, không cần update DB và không lưu
        // log thừa
        if (changes.isEmpty()) {
            return;
        }

        // 4. Xây dựng nội dung log hoàn chỉnh
        String detail = String.format("Người dùng %s(%s) đã thực hiện hành động: %s.",
                user.getEmail(), oldName, String.join(", ", changes));

        // 5. Lưu log (Nếu lưu log thất bại, toàn bộ quá trình update profile nên
        // rollback để đảm bảo tính toàn vẹn dữ liệu)
        SystemLog log = SystemLog.builder()
                .performedBy(user)
                .action(SystemAction.builder().name("USER_UPDATE").build())
                .targetUser(email)
                .detail(detail)
                .isSuccess(true)
                .build();

        systemLogService.saveLog(log);

    }

    @Transactional
    public void changePassword(String email, ChangePasswordForm form) {
        // 1 Tải user trước — fail-fast nếu email không tồn tại
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Email không tồn tại trong hệ thống"));

        // 2 Xác minh mật khẩu hiện tại — luôn phải check trước các rule khác
        if (!passwordEncoder.matches(user.getEmail()+form.getCurrentPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu hiện tại không chính xác");
        }

        // 3 Mật khẩu mới không được trùng với mật khẩu cũ
        if (passwordEncoder.matches(user.getEmail()+form.getNewPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Mật khẩu mới không được trùng với mật khẩu hiện tại");
        }

        // 4 Xác nhận mật khẩu mới phải khớp (double-check phía server, client cũng
        // validate)
        if (!form.getNewPassword().equals(form.getConfirmPassword())) {
            throw new IllegalArgumentException("Mật khẩu xác nhận không khớp với mật khẩu mới");
        }

        // 5 Encode & lưu — dirty-checking tự commit trong @Transactional
        user.setPasswordHash(passwordEncoder.encode(user.getEmail()+form.getNewPassword()));

        // 6. Lưu log (Nếu lưu log thất bại, toàn bộ quá trình update profile nên
        // rollback để đảm bảo tính toàn vẹn dữ liệu)
        String detail = "Người dùng " + user.getFullName() + " (" + email + ") đã đổi mật khẩu thành công";
        SystemLog log = SystemLog.builder()
                .performedBy(user)
                .action(SystemAction.builder().name("USER_UPDATE").build())
                .targetUser(email)
                .detail(detail)
                .isSuccess(true)
                .build();

        systemLogService.saveLog(log);

    }

    public org.springframework.data.domain.Page<User> findFilteredUsers(String keyword, String role, Boolean isActive,
            int page, int size) {
        org.springframework.data.domain.Pageable pageable = org.springframework.data.domain.PageRequest.of(page, size);
        return userRepo.findFilteredUsers(keyword, role, isActive, pageable);
    }

    public boolean existsByEmail(String email) {
        // Kiểm tra xem email đã tồn tại trong DB chưa
        return userRepo.findByEmail(email).isPresent();
    }

    @Transactional
    public void createNewInternalAccount(com.iecms.dto.UserCreate userDTO) {
        // 1. Tạo entity User mới
        User user = new User();
        user.setEmail(userDTO.getEmail());

        // 2. Mã hóa mật khẩu (Business Rule bắt buộc)
        String hash = userDTO.getEmail()+userDTO.getPassword();
        user.setPasswordHash(passwordEncoder.encode(hash));
        user.setFullName(userDTO.getFullName());
        user.setPhone(userDTO.getPhone());

        // Gắn Role (Quyền)
        com.iecms.entity.Role role = new com.iecms.entity.Role();
        role.setId(userDTO.getRoleId());
        user.setRole(role);
        user.setActive(true);

        // 4. Lưu xuống Database
        userRepo.save(user);

        // Ghi System Log tạo tài khoản mới
        try {
            String adminEmail = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication().getName();
            User performedBy = userRepo.findByEmail(adminEmail).orElse(null);
            SystemLog log = SystemLog.builder()
                    .performedBy(performedBy)
                    .action(SystemAction.builder().name("USER_CREATE").build())
                    .targetUser(user.getEmail())
                    .detail("Admin đã tạo mới tài khoản cho: " + user.getEmail())
                    .isSuccess(true)
                    .build();
            systemLogService.saveLog(log);
        } catch (Exception e) {
            // Bỏ qua lỗi ghi log để không làm sập chức năng chính
        }
    }

    public List<User> getAllActiveStaffs() {
        List<Role> roles = roleService.getAllActiveRoles();
        Role staffRole = roles.stream()
                .filter(role -> "STAFF".equals(role.getName()))
                .findFirst()
                .orElse(null);

        if (staffRole == null) {
            return List.of();
        }

        return userRepo.findAllActiveUserByRole(staffRole);
    }

    public User getUserByEmail(String email) {
        return userRepo.findByEmail(email).orElseThrow();
    }
}
