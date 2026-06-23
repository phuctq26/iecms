package com.iecms.repository;

import com.iecms.entity.SalesOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface SORepository extends JpaRepository<SalesOrder, Integer> {
    // Hàm đếm số lượng SO theo trạng thái
    long countByStatus(SalesOrder.SoStatus status);

    @Query(value = "SELECT so FROM SalesOrder so " +
            "JOIN FETCH so.partner " +
            "JOIN FETCH so.createdBy", countQuery = "SELECT COUNT(so) FROM SalesOrder so")
    Page<SalesOrder> findAllPaged(Pageable pageable);

    @Query(value = "SELECT so FROM SalesOrder so " +
            "JOIN FETCH so.partner " +
            "JOIN FETCH so.createdBy " +
            "WHERE (:query IS NULL OR :query = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(so.partner.name) LIKE LOWER(CONCAT('%', :query, '%'))) "
            +
            "AND (:status IS NULL OR so.status = :status)", countQuery = "SELECT COUNT(so) FROM SalesOrder so "
            +
            "WHERE (:query IS NULL OR :query = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(so.partner.name) LIKE LOWER(CONCAT('%', :query, '%'))) "
            +
            "AND (:status IS NULL OR so.status = :status)")
    Page<SalesOrder> findByFilters(@Param("query") String searchQuery, @Param("status") SalesOrder.SoStatus status, Pageable pageable);

    // (Đếm SO đã giao thành công hôm nay)
    @Query(value = "SELECT COUNT(id) FROM sales_orders WHERE status = 'COMPLETED' AND DATE(created_at) = CURRENT_DATE()", nativeQuery = true)
    long countSoCompletedToday();
}