package com.iecms.service;

import com.iecms.entity.PasswordResetToken;
import com.iecms.entity.User;
import com.iecms.repository.PasswordResetTokenRepository;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.repository.Repository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class OtpService {

    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final UserRepository userRepository;
    private static final int OTP_EXPIRATION_MINUTES = 5;
    private static final int TOKEN_EXPIRATION_MINUTES = 15;
    private final SecureRandom random = new SecureRandom();

    @Transactional
    public String generateOtp(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy email"));
        Optional<PasswordResetToken> option = passwordResetTokenRepository.findByUserEmail(email);
        int otpValue = 100000 + random.nextInt(900000);
        String otp = String.valueOf(otpValue);
        LocalDateTime expireTime = LocalDateTime.now().plusMinutes(OTP_EXPIRATION_MINUTES);

        PasswordResetToken prt;
        if (option.isPresent()) {
            prt = option.get();
        } else {
            prt = new PasswordResetToken();
            prt.setUser(user);
        }
        prt.setOtp(otp);
        prt.setOtpExpiration(expireTime);
        passwordResetTokenRepository.save(prt);
        return otp;
    }

    @Transactional
    public boolean validateOtp(String email, String otp) {
        PasswordResetToken prt = passwordResetTokenRepository.findByUserEmail(email).orElse(null);
        if (prt == null || prt.getOtp() == null) {
            return false;
        }
        boolean isValid = (prt.getOtp().equals(otp) && LocalDateTime.now().isBefore(prt.getOtpExpiration()));
        if(isValid){
            prt.setOtp(null);
            prt.setOtpExpiration(null);
            passwordResetTokenRepository.save(prt);
        }
        return isValid;
    }

    // --- Reset Token Methods ---

    @Transactional
    public String generateResetToken(String email) {
        String token = java.util.UUID.randomUUID().toString();
        LocalDateTime expireTime = LocalDateTime.now().plusMinutes(TOKEN_EXPIRATION_MINUTES);
        PasswordResetToken prt = passwordResetTokenRepository.findByUserEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy email"));
        prt.setResetToken(token);
        prt.setTokenExpiration(expireTime);
        passwordResetTokenRepository.save(prt);
        return token;
    }

    @Transactional
    public boolean validateResetToken(String email, String token) {
        if (email == null || token == null) {
            return false;
        }
        PasswordResetToken prt = passwordResetTokenRepository.findByResetToken(token).orElse(null);
        if (prt == null || prt.getUser() == null) {
            return false;
        }
        boolean isValid = (prt.getUser().getEmail().equals(email)
                && prt.getTokenExpiration().isAfter(LocalDateTime.now()));
        if (isValid) {
            prt.setResetToken(null);
            prt.setTokenExpiration(null);
            passwordResetTokenRepository.save(prt);
        }
        return isValid;
    }
}
