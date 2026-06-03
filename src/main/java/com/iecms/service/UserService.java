package com.iecms.service;

import com.iecms.dto.ChangePasswordForm;
import com.iecms.dto.ProfileUpdateForm;

public interface UserService {
    void processForgotPassword(String email);

    void updateProfile(String email, ProfileUpdateForm form);

    void changePassword(String email, ChangePasswordForm form);
}
