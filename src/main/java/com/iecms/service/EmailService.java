package com.iecms.service;

public interface EmailService {
    void sendNewPasswordToEmail(String email, String newPassword);
}
