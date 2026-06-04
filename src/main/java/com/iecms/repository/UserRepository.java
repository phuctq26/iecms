package com.iecms.repository;

import com.iecms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Integer> {

    Optional<User> findByEmail(String email);

    /** Đếm user theo trạng thái active */
    long countByIsActive(boolean isActive);

    /** Đếm user theo tên role (case-insensitive) */
    @Query("SELECT COUNT(u) FROM User u WHERE UPPER(u.role.name) = UPPER(:roleName)")
    long countByRoleName(@Param("roleName") String roleName);

    /** Lấy tất cả role name đang tồn tại cùng số lượng user */
    @Query("SELECT u.role.name, COUNT(u) FROM User u GROUP BY u.role.name ORDER BY u.role.name")
    List<Object[]> countGroupByRole();
}
