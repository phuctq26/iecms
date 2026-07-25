package com.iecms.repository;

import com.iecms.entity.Role;
import com.iecms.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

        Optional<User> findByEmail(String email);

        boolean existsByPhone(String phone);

        /**
         * Tìm user theo email, JOIN FETCH role trong cùng 1 SQL.
         * Dùng ở những chỗ ngoài @Transactional (login handler, filter...)
         * để tránh LazyInitializationException khi truy cập user.getRole().
         */
        @Query("SELECT u FROM User u JOIN FETCH u.role WHERE u.email = :email")
        Optional<User> findByEmailWithRole(@Param("email") String email);

        /** Đếm user theo trạng thái active */
        long countByIsActive(boolean isActive);

        /**
         * Đếm user theo force_password_change — 1 câu COUNT SQL,
         * không load entity về Java như findAll().stream().filter()
         */
        // long countByForcePasswordChange(boolean forcePasswordChange);

        /** Đếm user theo tên role (case-insensitive) */
        @Query("SELECT COUNT(u) FROM User u WHERE UPPER(u.role.name) = UPPER(:roleName)")
        long countByRoleName(@Param("roleName") String roleName);

        /** Lấy tất cả role name đang tồn tại cùng số lượng user */
        @Query("SELECT u.role.name, COUNT(u) FROM User u GROUP BY u.role.name ORDER BY u.role.name")
        List<Object[]> countGroupByRole();

        /**
         * Lấy toàn bộ User + Role trong 1 câu SQL duy nhất (JOIN FETCH).
         * Dùng thay thế findAll() để loại bỏ hoàn toàn N+1 query problem.
         */
        @Query("SELECT u FROM User u JOIN FETCH u.role ORDER BY u.id")
        List<User> findAllWithRole();

        @Query(value = "SELECT u FROM User u JOIN FETCH u.role WHERE " +
                        "(:keyword IS NULL OR :keyword = '' OR UPPER(u.fullName) LIKE UPPER(CONCAT('%', :keyword, '%')) OR UPPER(u.email) LIKE UPPER(CONCAT('%', :keyword, '%'))) AND "
                        +
                        "(:role IS NULL OR :role = '' OR u.role.name = :role) AND " +
                        "(:isActive IS NULL OR u.isActive = :isActive)", countQuery = "SELECT COUNT(u) FROM User u WHERE "
                                        +
                                        "(:keyword IS NULL OR :keyword = '' OR UPPER(u.fullName) LIKE UPPER(CONCAT('%', :keyword, '%')) OR UPPER(u.email) LIKE UPPER(CONCAT('%', :keyword, '%'))) AND "
                                        +
                                        "(:role IS NULL OR :role = '' OR u.role.name = :role) AND " +
                                        "(:isActive IS NULL OR u.isActive = :isActive)")
        Page<User> findFilteredUsers(
                        @Param("keyword") String keyword,
                        @Param("role") String role,
                        @Param("isActive") Boolean isActive,
                        Pageable pageable);

    @Query("SELECT u FROM User u JOIN FETCH u.role WHERE u.role = :role AND u.isActive = true")
    List<User> findAllActiveUserByRole(@Param("role") Role role);

    @Query("SELECT u FROM User u WHERE UPPER(u.role.name) LIKE UPPER(CONCAT('%', :roleName, '%')) AND u.isActive = true")
    List<User> findActiveUsersByRoleNameContaining(@Param("roleName") String roleName);
}
