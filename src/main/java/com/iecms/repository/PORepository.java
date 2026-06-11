package com.iecms.repository;

import com.iecms.entity.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PORepository extends JpaRepository<PurchaseOrder, Integer> {
        @Query(value = "SELECT po FROM PurchaseOrder po " +
                        "JOIN FETCH po.supplier " +
                        "JOIN FETCH po.createdBy", countQuery = "SELECT COUNT(po) FROM PurchaseOrder po")
        Page<PurchaseOrder> findAllPaged(Pageable pageable);

        @Query(value = "SELECT po FROM PurchaseOrder po " +
                        "JOIN FETCH po.supplier " +
                        "JOIN FETCH po.createdBy " +
                        "WHERE (:query IS NULL OR :query = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(po.supplier.name) LIKE LOWER(CONCAT('%', :query, '%'))) "
                        +
                        "AND (:status IS NULL OR po.status = :status)", countQuery = "SELECT COUNT(po) FROM PurchaseOrder po "
                                        +
                                        "WHERE (:query IS NULL OR :query = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(po.supplier.name) LIKE LOWER(CONCAT('%', :query, '%'))) "
                                        +
                                        "AND (:status IS NULL OR po.status = :status)")
        Page<PurchaseOrder> findByFilters(@Param("query") String query,
                        @Param("status") PurchaseOrder.PoStatus status,
                        Pageable pageable);

        Optional<PurchaseOrder> findByCode(String code);

        // Đếm số đơn theo trạng thái (chờ duyệt)
        long countByStatus(PurchaseOrder.PoStatus status);
}
