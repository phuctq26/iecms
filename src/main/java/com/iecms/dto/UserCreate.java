package com.iecms.dto;

import jakarta.validation.constraints.*;

public class UserCreate {
    @NotBlank(message = "Email đăng nhập không được để trống")
    @Email(message = "Email không đúng định dạng hợp lệ (ví dụ: ten@tencongty.com)")
    private String email;

    @NotBlank(message = "Mật khẩu ban đầu không được phép để trống.")
    @Size(min = 8, max = 100, message = "Mật khẩu nội bộ bắt buộc từ 8 đến 100 ký tự.")
    private String password;

    @NotBlank(message = "Họ và tên nhân viên không được để trống.")
    @Size(max = 255, message = "Tên nhân viên không vượt quá 255 ký tự.")
    private String fullName;

    @Pattern(regexp = "^(0[0-9]{9})?$", message = "Số điện thoại phải bắt đầu bằng số 0 và có 10 chữ số")
    private String phone;

    @NotNull(message = "Vui lòng chọn vai trò/phân quyền hợp lệ cho nhân viên.")
    private Integer roleId;

    public UserCreate() {
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Integer getRoleId() { return roleId; }
    public void setRoleId(Integer roleId) { this.roleId = roleId; }
}
