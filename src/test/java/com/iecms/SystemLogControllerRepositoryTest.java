package com.iecms;

import com.iecms.entity.*;
import com.iecms.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest
public class SystemLogControllerRepositoryTest {
    @Autowired
    private SystemLogRepository systemLogRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private SystemActionRepository systemActionRepository;

    @Test
    void shouldSaveSystemLog() {

        Role role = roleRepository.save(
                Role.builder()
                        .name("ADMIN_TEST_" + System.currentTimeMillis())
                        .build()
        );

        User user = userRepository.save(
                User.builder()
                        .email("admin_" + System.currentTimeMillis() + "@test.com")
                        .passwordHash("hash")
                        .fullName("Admin")
                        .role(role)
                        .forcePasswordChange(false)
                        .isActive(true)
                        .build()
        );

        SystemAction action = systemActionRepository.findByName("CREATE_USER")
                .orElseGet(() -> systemActionRepository.save(SystemAction.builder().name("CREATE_USER").build()));

        SystemLog log = SystemLog.builder()
                .performedBy(user)
                .action(action)
                .detail("Created user")
                .isSuccess(true)
                .build();

        SystemLog saved =
                systemLogRepository.save(log);

        assertNotNull(saved);
    }

    @Autowired
    private javax.sql.DataSource dataSource;

    @Test
    void testCheckProductAndSkuFormats() throws Exception {
        try (java.sql.Connection conn = dataSource.getConnection()) {
            System.out.println("=== SAMPLE PRODUCTS ===");
            try (java.sql.ResultSet rs = conn.createStatement().executeQuery("SELECT code, name FROM products LIMIT 15")) {
                while (rs.next()) {
                    System.out.println("PRODUCT CODE: " + rs.getString("code") + " | Name: " + rs.getString("name"));
                }
            }
            System.out.println("=== SAMPLE SKUS ===");
            try (java.sql.ResultSet rs = conn.createStatement().executeQuery(
                "SELECT s.code, p.code as p_code, p.name, c.name as c_name, sz.name as sz_name " +
                "FROM skus s " +
                "JOIN products p ON s.product_id = p.id " +
                "JOIN color c ON s.color_id = c.id " +
                "JOIN size sz ON s.size_id = sz.id LIMIT 20")) {
                while (rs.next()) {
                    System.out.println("SKU CODE: " + rs.getString("code") 
                        + " | Product Code: " + rs.getString("p_code")
                        + " | Product Name: " + rs.getString("name")
                        + " | Color: " + rs.getString("c_name")
                        + " | Size: " + rs.getString("sz_name"));
                }
            }
        }
    }
}
