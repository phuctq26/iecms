package com.iecms.repository;

import com.iecms.entity.SalesOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface SORepository extends JpaRepository<SalesOrder, Integer> {
    // Hàm đếm số lượng SO theo trạng thái
    long countByStatus(SalesOrder.SoStatus status);

    Optional<SalesOrder> findByCode(String code);

    @Query("SELECT so FROM SalesOrder so " +
           "JOIN FETCH so.partner " +
           "LEFT JOIN FETCH so.createdBy " +
           "LEFT JOIN FETCH so.pickedBy " +
           "WHERE so.code = :code")
    Optional<SalesOrder> findByCodeWithPartnerAndCreatorAndPicker(@Param("code") String code);

    // ── ORDER LOG QUERIES ──────────────────────────────────────────────────────

    /**
     * Search SOs for the Order Log with optional filters.
     * Action categories: "created-out" → PENDING; "approved" → APPROVED/PICKING/PICKED;
     * "completed-out" → COMPLETED; "cancelled" → CANCELLED/EXCEPTION; "pending" → PENDING.
     */
    @Query(value = "SELECT so FROM SalesOrder so " +
           "JOIN FETCH so.partner " +
           "JOIN FETCH so.createdBy " +
           "LEFT JOIN FETCH so.approvedBy " +
           "LEFT JOIN FETCH so.pickedBy " +
           "WHERE (:startDate IS NULL OR so.createdAt >= :startDate) " +
           "AND (:endDate IS NULL OR so.createdAt <= :endDate) " +
           "AND (:ticketCode IS NULL OR :ticketCode = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :ticketCode, '%'))) " +
           "AND (:action IS NULL OR :action = '' OR " +
           "  (:action = 'created-out' AND so.status = com.iecms.entity.SalesOrder.SoStatus.PENDING) OR " +
           "  (:action = 'approved' AND so.status IN (com.iecms.entity.SalesOrder.SoStatus.APPROVED, com.iecms.entity.SalesOrder.SoStatus.PICKING, com.iecms.entity.SalesOrder.SoStatus.PICKED)) OR " +
           "  (:action = 'completed-out' AND so.status = com.iecms.entity.SalesOrder.SoStatus.COMPLETED) OR " +
           "  (:action = 'cancelled' AND so.status IN (com.iecms.entity.SalesOrder.SoStatus.CANCELLED, com.iecms.entity.SalesOrder.SoStatus.EXCEPTION)) OR " +
           "  (:action = 'pending' AND so.status = com.iecms.entity.SalesOrder.SoStatus.PENDING)) " +
           "AND (:actor IS NULL OR :actor = '' OR " +
           "  LOWER(so.createdBy.email) = LOWER(:actor) OR " +
           "  LOWER(COALESCE(so.approvedBy.email, '')) = LOWER(:actor) OR " +
           "  LOWER(COALESCE(so.pickedBy.email, '')) = LOWER(:actor))",
           countQuery = "SELECT COUNT(so) FROM SalesOrder so " +
           "LEFT JOIN so.approvedBy " +
           "LEFT JOIN so.pickedBy " +
           "WHERE (:startDate IS NULL OR so.createdAt >= :startDate) " +
           "AND (:endDate IS NULL OR so.createdAt <= :endDate) " +
           "AND (:ticketCode IS NULL OR :ticketCode = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :ticketCode, '%'))) " +
           "AND (:action IS NULL OR :action = '' OR " +
           "  (:action = 'created-out' AND so.status = com.iecms.entity.SalesOrder.SoStatus.PENDING) OR " +
           "  (:action = 'approved' AND so.status IN (com.iecms.entity.SalesOrder.SoStatus.APPROVED, com.iecms.entity.SalesOrder.SoStatus.PICKING, com.iecms.entity.SalesOrder.SoStatus.PICKED)) OR " +
           "  (:action = 'completed-out' AND so.status = com.iecms.entity.SalesOrder.SoStatus.COMPLETED) OR " +
           "  (:action = 'cancelled' AND so.status IN (com.iecms.entity.SalesOrder.SoStatus.CANCELLED, com.iecms.entity.SalesOrder.SoStatus.EXCEPTION)) OR " +
           "  (:action = 'pending' AND so.status = com.iecms.entity.SalesOrder.SoStatus.PENDING)) " +
           "AND (:actor IS NULL OR :actor = '' OR " +
           "  LOWER(so.createdBy.email) = LOWER(:actor) OR " +
           "  LOWER(COALESCE(so.approvedBy.email, '')) = LOWER(:actor) OR " +
           "  LOWER(COALESCE(so.pickedBy.email, '')) = LOWER(:actor))")
    Page<SalesOrder> searchForOrderLog(
           @Param("startDate") java.time.LocalDateTime startDate,
           @Param("endDate") java.time.LocalDateTime endDate,
           @Param("ticketCode") String ticketCode,
           @Param("action") String action,
           @Param("actor") String actor,
           Pageable pageable);

    /** Count SOs by status for KPI cards on Order Log page */
    @Query("SELECT so.status, COUNT(so) FROM SalesOrder so " +
           "WHERE so.createdAt >= :startDate AND so.createdAt <= :endDate " +
           "GROUP BY so.status")
    List<Object[]> countByStatusInPeriod(
           @Param("startDate") java.time.LocalDateTime startDate,
           @Param("endDate") java.time.LocalDateTime endDate);
}