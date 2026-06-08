package com.iecms.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class UserUpdate {
    @NotBlank(message = "Họ và tên nhân viên không được để trống.")
    @Size(max = 255, message = "Tên nhân viên không vượt quá 255 ký tự.")
    private String fullName;

    // Số điện thoại có thể để trống, nhưng nếu nhập thì phải đúng định dạng
    @Pattern(regexp = "^(0[0-9]{9})?$", message = "Số điện thoại phải bắt đầu bằng số 0 và có đúng 10 chữ và không chứa ký tự đặc biệt ")
    private String phone;

    private Integer roleId;
    private String email; // Hiển thị trên form cho giao diện biết

    public UserUpdate() {
    }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public Integer getRoleId() { return roleId; }
    public void setRoleId(Integer roleId) { this.roleId = roleId; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}