package com.iecms.repository;

import com.iecms.entity.InventoryCheck;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface InventoryCheckRepository extends JpaRepository<InventoryCheck, Integer> {
    java.util.List<InventoryCheck> findByReferenceSoCode(String soCode);

    @Query("SELECT ic FROM InventoryCheck ic JOIN FETCH ic.assignedStaff WHERE ic.code = :code")
    Optional<InventoryCheck> findByCodeWithStaff(@Param("code") String code);

    /**
     * Tìm kiếm + lọc phân trang danh sách phiếu kiểm kê.
     * - JOIN FETCH đầy đủ các association lazy để tránh LazyInitializationException khi Thymeleaf render.
     * - countQuery tách biệt để tránh lỗi "cannot simultaneously fetch multiple bags" với phân trang.
     */
    @Query(value = "SELECT ic FROM InventoryCheck ic " +
                   "JOIN FETCH ic.sku s " +
                   "JOIN FETCH s.product p " +
                   "JOIN FETCH s.color col " +
                   "JOIN FETCH s.size sz " +
                   "LEFT JOIN FETCH s.storageZone z " +
                   "LEFT JOIN FETCH ic.createdBy u " +
                   "WHERE (:keyword IS NULL OR :keyword = '' " +
                   "   OR LOWER(ic.code) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
                   "   OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                   "AND (:status IS NULL OR ic.status = :status) " +
                   "AND (:zoneId IS NULL OR z.id = :zoneId) " +
                   "ORDER BY ic.createdAt DESC",
           countQuery = "SELECT COUNT(ic) FROM InventoryCheck ic " +
                        "JOIN ic.sku s " +
                        "LEFT JOIN s.storageZone z " +
                        "WHERE (:keyword IS NULL OR :keyword = '' " +
                        "   OR LOWER(ic.code) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
                        "   OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                        "AND (:status IS NULL OR ic.status = :status) " +
                        "AND (:zoneId IS NULL OR z.id = :zoneId)")
    Page<InventoryCheck> searchChecks(
            @Param("keyword") String keyword,
            @Param("status") InventoryCheck.CheckStatus status,
            @Param("zoneId") Integer zoneId,
            Pageable pageable);
}
