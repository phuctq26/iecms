package com.iecms.repository;

import com.iecms.entity.PurchaseOrder;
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

    java.util.List<SalesOrder> findByPickedByIdAndStatusIn(int pickedById, java.util.List<SalesOrder.SoStatus> statuses);

    @Query("SELECT so FROM SalesOrder so JOIN FETCH so.partner LEFT JOIN FETCH so.pickedBy WHERE so.code = :code")
    java.util.Optional<SalesOrder> findByCodeWithDetails(@Param("code") String code);

    @Query(value = "SELECT so FROM SalesOrder so " +
            "JOIN FETCH so.partner " +
            "JOIN FETCH so.createdBy u " +
            "WHERE u.id = :userId",
            countQuery = "SELECT COUNT(so) FROM SalesOrder so WHERE so.createdBy.id = :userId")
    Page<SalesOrder> findAllByCreatedByIdPaged(@Param("userId") int id, Pageable pageable);

    @Query(value = "SELECT so FROM SalesOrder so " +
            "JOIN FETCH so.partner p " +
            "JOIN FETCH so.createdBy u " +
            "WHERE u.id = :userId " +
            "AND (:query IS NULL OR :query = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
            "AND (:status IS NULL OR so.status = :status)",
            countQuery = "SELECT COUNT(so) FROM SalesOrder so " +
                    "WHERE so.createdBy.id = :userId " +
                    "AND (:query IS NULL OR :query = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(so.partner.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                    "AND (:status IS NULL OR so.status = :status)")
    Page<SalesOrder> findByFiltersAndCreatedById(@Param("query") String query,
                                                 @Param("status") SalesOrder.SoStatus status,
                                                 @Param("userId") int userId,
                                                 Pageable pageable);
}