package com.iecms.service;

import com.iecms.dto.ChangePasswordForm;
import com.iecms.dto.ProfileUpdateForm;
import com.iecms.dto.UserCreate;
import com.iecms.entity.User;

import java.util.List;
import java.util.Optional;

public interface UserService {
    void processForgotPassword(String email);

    boolean existsByEmail(String email);
    void createNewInternalAccount(UserCreate userDTO);

    /** Lấy toàn bộ danh sách user */
    List<User> findAll();

    /** Tìm user theo id */
    Optional<User> findById(int id);

    /** Lưu (tạo mới / cập nhật) user */
    User save(User user);

    /** Đếm tổng số user */
    long countTotal();

    /** Đếm số user đang hoạt động */
    long countActive();

    /** Đếm số user bị khoá */
    long countInactive();

    /** Đếm số user cần đổi mật khẩu */
    long countForcePasswordChange();

    void updateProfile(String email, ProfileUpdateForm form);

    void changePassword(String email, ChangePasswordForm form);

    /** Trả về mảng [roleName, count] được group theo từng role */
    java.util.List<Object[]> countGroupByRole();

    /** Tìm kiếm, lọc và phân trang tài khoản */
    org.springframework.data.domain.Page<User> findFilteredUsers(String keyword, String role, Boolean isActive, int page, int size);
}
