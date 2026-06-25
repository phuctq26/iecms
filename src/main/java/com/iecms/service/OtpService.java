package com.iecms.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
public class OtpService {

    private final Map<String, OtpInfo> otpCache = new ConcurrentHashMap<>();

    private final Map<String, TokenInfo> tokenCache = new ConcurrentHashMap<>();

    private static final int OTP_EXPIRATION_MINUTES = 5;
    private static final int TOKEN_EXPIRATION_MINUTES = 15;
    private final SecureRandom random = new SecureRandom();

    public String generateOtp(String email) {
        // Generate 6-digit random number
        int otpValue = 100000 + random.nextInt(900000);
        String otp = String.valueOf(otpValue);

        OtpInfo otpInfo = new OtpInfo(otp, LocalDateTime.now().plusMinutes(OTP_EXPIRATION_MINUTES));
        otpCache.put(email, otpInfo);

        return otp;
    }

    public boolean validateOtp(String email, String otp) {
        OtpInfo otpInfo = otpCache.get(email);

        if (otpInfo == null) {
            return false;
        }

        if (LocalDateTime.now().isAfter(otpInfo.getExpirationTime())) {
            otpCache.remove(email); // Clean up expired OTP
            return false;
        }

        return otpInfo.getOtp().equals(otp);
    }

    public void clearOtp(String email) {
        otpCache.remove(email);
    }

    // --- Reset Token Methods ---

    public String generateResetToken(String email) {
        String token = java.util.UUID.randomUUID().toString();
        tokenCache.put(token, new TokenInfo(email, LocalDateTime.now().plusMinutes(TOKEN_EXPIRATION_MINUTES)));
        return token;
    }

    public boolean validateResetToken(String email, String token) {
        if (email == null || token == null) {
            return false;
        }

        TokenInfo tokenInfo = tokenCache.get(token);
        if (tokenInfo == null || !tokenInfo.getEmail().equals(email)) {
            return false;
        }
        if (LocalDateTime.now().isAfter(tokenInfo.getExpirationTime())) {
            tokenCache.remove(token);
            return false;
        }
        return true;
    }

    public void clearResetToken(String token) {
        tokenCache.remove(token);
    }

    // Inner classes
    private static class OtpInfo {
        private final String otp;
        private final LocalDateTime expirationTime;

        public OtpInfo(String otp, LocalDateTime expirationTime) {
            this.otp = otp;
            this.expirationTime = expirationTime;
        }

        public String getOtp() {
            return otp;
        }

        public LocalDateTime getExpirationTime() {
            return expirationTime;
        }
    }

    private static class TokenInfo {
        private final String email;
        private final LocalDateTime expirationTime;

        public TokenInfo(String email, LocalDateTime expirationTime) {
            this.email = email;
            this.expirationTime = expirationTime;
        }

        public String getEmail() {
            return email;
        }

        public LocalDateTime getExpirationTime() {
            return expirationTime;
        }
    }

    @Scheduled(fixedRate = 30000)
    public void cleanupOtpAndToken() {
        log.info("[OTP CLEANUP] Bắt đầu xoá các OTP và Token hết hạn...");
        int[] removedCount = { 0, 0 };

        otpCache.forEach((key, value) -> {
            if (value.getExpirationTime().isBefore(LocalDateTime.now())) {
                otpCache.remove(key);
                removedCount[0]++;
            }
        });

        tokenCache.forEach((key, value) -> {
            if (value.getExpirationTime().isBefore(LocalDateTime.now())) {
                tokenCache.remove(key);
                removedCount[1]++;
            }
        });

        if (removedCount[0] > 0 || removedCount[1] > 0) {
            log.info("[OTP CLEANUP] Đã dọn dẹp thành công: {} mã OTP và {} mã Token hết hạn.",
                    removedCount[0], removedCount[1]);
        } else {
            log.info("[OTP CLEANUP] Hệ thống sạch sẽ, không có rác cần dọn.");
        }
    }

}
