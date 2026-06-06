package com.iecms.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class UserCreate {
    @NotBlank(message = "Email tài khoản không được phép để trống.")
    @Email(message = "Định dạng Email không hợp lệ (VD: quyen@iecms.com).")
    @Size(max = 100, message = "Độ dài tài khoản email không được vượt quá 100 ký tự.")
    private String email;

    @NotBlank(message = "Mật khẩu ban đầu không được phép để trống.")
    @Size(min = 6, max = 100, message = "Mật khẩu nội bộ bắt buộc từ 6 đến 100 ký tự.")
    private String password;

    @NotBlank(message = "Họ và tên nhân viên không được để trống.")
    @Size(max = 255, message = "Tên nhân viên không vượt quá 255 ký tự.")
    private String fullName;

    @NotBlank(message = "Số điện thoại liên hệ không được để trống.")
    @Size(max = 50, message = "Số điện thoại không hợp lệ.")
    private String phone;

    @NotNull(message = "Vui lòng chọn vai trò/phân quyền hợp lệ cho nhân viên.")
    private Integer roleId;

    // 1. CONSTRUCTOR RỖNG (Bắt buộc để Spring khởi tạo object)
    public UserCreate() {
    }

    // 2. GETTERS & SETTERS (Bắt buộc để Spring đổ dữ liệu từ Form vào Object)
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
