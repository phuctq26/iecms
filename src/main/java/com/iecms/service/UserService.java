package com.iecms.service;

import com.iecms.entity.User;

import java.util.List;
import java.util.Optional;

public interface UserService {
    void processForgotPassword(String email);

    /** Lấy toàn bộ danh sách user */
    List<User> findAll();

    /** Tìm user theo id */
    Optional<User> findById(int id);

    /** Lưu (tạo mới / cập nhật) user */
    User save(User user);

    /** Xoá user theo id */
    void deleteById(int id);

    /** Đếm tổng số user */
    long countTotal();

    /** Đếm số user đang hoạt động */
    long countActive();

    /** Đếm số user bị khoá */
    long countInactive();

    /** Đếm số user cần đổi mật khẩu */
    long countForcePasswordChange();

    /** Tạo user mới với rawPassword */
    void createUser(User user, String roleName, String rawPassword);

    /** Cập nhật thông tin profile */
    void updateProfile(String email, com.iecms.dto.ProfileUpdateForm form);

    /** Đổi mật khẩu */
    void changePassword(String email, com.iecms.dto.ChangePasswordForm form);
}
