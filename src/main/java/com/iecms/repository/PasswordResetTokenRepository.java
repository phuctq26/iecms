package com.iecms.repository;

import com.iecms.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {
    Optional<PasswordResetToken> findByUserEmail(String email);
    Optional<PasswordResetToken> findByResetToken(String resetToken);
    void deleteByUserEmail(String email);

    // Xóa các dòng dữ liệu mà cả OTP và Token đều đã hết hạn
    @Modifying
    @Transactional
    @Query("DELETE FROM PasswordResetToken t WHERE t.otpExpiration < :now AND (t.tokenExpiration IS NULL OR t.tokenExpiration < :now)")
    void deleteExpiredTokens(@Param("now") LocalDateTime now);
}
