package com.iecms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class IecmsApplication {

    public static void main(String[] args) {
        SpringApplication.run(IecmsApplication.class, args);
    }

    @org.springframework.context.annotation.Bean
    public org.springframework.boot.CommandLineRunner initAdminUser(
            com.iecms.repository.UserRepository userRepo,
            com.iecms.repository.RoleRepository roleRepo,
            org.springframework.security.crypto.password.PasswordEncoder passwordEncoder) {
        return args -> {
            if (userRepo.findByEmail("admin@iecms.com").isEmpty()) {
                com.iecms.entity.Role adminRole = roleRepo.findByName("ADMIN").orElseGet(() -> {
                    com.iecms.entity.Role role = new com.iecms.entity.Role();
                    role.setName("ADMIN");
                    return roleRepo.save(role);
                });

                com.iecms.entity.User admin = new com.iecms.entity.User();
                admin.setEmail("admin@iecms.com");
                admin.setPasswordHash(passwordEncoder.encode("123456"));
                admin.setFullName("Super Admin");
                admin.setRole(adminRole);
                admin.setActive(true);
                admin.setForcePasswordChange(false);
                userRepo.save(admin);
                System.out.println("Tạo thành công tài khoản Admin: admin@iecms.com / 123456");
            }
        };
    }
}
