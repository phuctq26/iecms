package com.iecms;

import com.iecms.entity.*;
import com.iecms.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@DataJpaTest
public class SystemLogControllerRepositoryTest {
    @Autowired
    private SystemLogRepository systemLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;


    @Test
    void shouldSaveSystemLog() {

        Role role = roleRepository.save(
                Role.builder()
                        .name("ADMIN")
                        .build()
        );

        User user = userRepository.save(
                User.builder()
                        .email("admin@test.com")
                        .passwordHash("hash")
                        .fullName("Admin")
                        .role(role)
                        .forcePasswordChange(false)
                        .isActive(true)
                        .build()
        );

        SystemLog log = SystemLog.builder()
                .performedBy(user)
                .action(SystemAction.builder().name("CREATE_USER").build())
                .detail("Created user")
                .isSuccess(true)
                .build();

        SystemLog saved =
                systemLogRepository.save(log);

        assertNotNull(saved);
    }
}
