package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name="email", length=100, nullable = false, unique = true)
    private String email;

    @Column(name="password_hash", length=100, nullable = false)
    private String passwordHash;

    @Column(name="full_name", length = 255, nullable = false)
    private String fullName;

    @Column(name="phone", length=20)
    private String phone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Builder.Default
    @Column(name="force_password_change", nullable = false)
    private boolean forcePasswordChange = false;

    @Column(name="is_active",  nullable = false)
    private boolean isActive;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;
}
