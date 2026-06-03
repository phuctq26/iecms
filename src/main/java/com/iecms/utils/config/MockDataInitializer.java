package com.iecms.utils.config;

import com.iecms.entity.*;
import com.iecms.repository.*;
import net.datafaker.Faker;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.*;

import java.time.LocalDateTime;

@Configuration
@Profile("dev")
public class MockDataInitializer {

    @Bean
    public CommandLineRunner initMockSystemLogData(UserRepository userRepo, SystemLogRepository systemLogRepo) {
        return args -> {

            Faker faker = new Faker();

            User user1 = userRepo.findById(1).orElseThrow();
            User user2 = userRepo.findById(2).orElseThrow();
            User user3 = userRepo.findById(3).orElseThrow();
            User user4 = userRepo.findById(4).orElseThrow();

            for (int i = 0; i < 100; i++){
                systemLogRepo.save(
                        SystemLog.builder()
                                .performedBy(faker.options().option(user1, user2, user3, user4))
                                .actionType(faker.options().option("LOGIN_SUCCESS", "USER_UPDATE", "LOGIN_FAILURE"))
                                .targetUser(faker.internet().username())
                                .detail(faker.lorem().paragraph())
                                .isSuccess(faker.bool().bool())
                                .createdAt(LocalDateTime.now().minusDays(faker.number().numberBetween(0, 30)))
                                .build()
                );
            }
        };
    }
}
