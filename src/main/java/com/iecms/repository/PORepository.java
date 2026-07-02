package com.iecms.repository;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.PurchaseOrderItem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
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
                "JOIN FETCH po.createdBy u " +
                "WHERE u.id = :userId",
                countQuery = "SELECT COUNT(po) FROM PurchaseOrder po WHERE po.createdBy.id = :userId")
        Page<PurchaseOrder> findAllByCreatedByIdPaged(@Param("userId") int userId, Pageable pageable);

        @Query(value = "SELECT po FROM PurchaseOrder po " +
                "JOIN FETCH po.supplier " +
                "JOIN FETCH po.createdBy " +
                "WHERE (:query IS NULL OR :query = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(po.supplier.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                "AND (:status IS NULL OR po.status = :status) " +
                "AND (:startDate IS NULL OR po.createdAt >= :startDate) " +
                "AND (:endDate IS NULL OR po.createdAt <= :endDate)",
                countQuery = "SELECT COUNT(po) FROM PurchaseOrder po " +
                        "WHERE (:query IS NULL OR :query = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(po.supplier.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                        "AND (:status IS NULL OR po.status = :status) " +
                        "AND (:startDate IS NULL OR po.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR po.createdAt <= :endDate)")
        Page<PurchaseOrder> findByFilters(
                @Param("query") String query,
                @Param("status") PurchaseOrder.PoStatus status,
                @Param("startDate") LocalDateTime startDate,
                @Param("endDate") LocalDateTime endDate,
                Pageable pageable);

        @Query(value = "SELECT po FROM PurchaseOrder po " +
                "JOIN FETCH po.supplier s " +
                "JOIN FETCH po.createdBy u " +
                "WHERE u.id = :userId " +
                "AND (:query IS NULL OR :query = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(s.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                "AND (:status IS NULL OR po.status = :status) " +
                "AND (:startDate IS NULL OR po.createdAt >= :startDate) " +
                "AND (:endDate IS NULL OR po.createdAt <= :endDate)",
                countQuery = "SELECT COUNT(po) FROM PurchaseOrder po " +
                        "WHERE po.createdBy.id = :userId " +
                        "AND (:query IS NULL OR :query = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(po.supplier.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                        "AND (:status IS NULL OR po.status = :status) " +
                        "AND (:startDate IS NULL OR po.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR po.createdAt <= :endDate)")
        Page<PurchaseOrder> findByFiltersAndCreatedById(@Param("query") String query,
                                                        @Param("status") PurchaseOrder.PoStatus status,
                                                        @Param("startDate") LocalDateTime startDate,
                                                        @Param("endDate") LocalDateTime endDate,
                                                        @Param("userId") int userId,
                                                        Pageable pageable);

        Optional<PurchaseOrder> findByCode(String code);

        @Query("SELECT po FROM PurchaseOrder po " +
                        "JOIN FETCH po.supplier " +
                        "LEFT JOIN FETCH po.approvedBy " +
                        "WHERE po.code = :code")
        Optional<PurchaseOrder> findByCodeWithSupplierAndApprovedBy(@Param("code") String code);

        // Đếm số đơn theo trạng thái (chờ duyệt)
        long countByStatus(PurchaseOrder.PoStatus status);

        // Lay ra danh sach po gan cho staff o trang thai approved hoac receiving
        @Query("SELECT po.code, po.supplier.name, SUM(poi.expectedQty), po.createdAt, po.status " +
                        "FROM PurchaseOrder po " +
                        "LEFT JOIN PurchaseOrderItem poi ON poi.purchaseOrder = po " +
                        "WHERE po.receivedBy.id = :staffId " +
                        "AND po.status in :statuses " +
                        "GROUP BY po.code, po.supplier.name, po.createdAt, po.status " +
                        "ORDER BY CASE WHEN po.status = com.iecms.entity.PurchaseOrder.PoStatus.RECEIVING THEN 0 ELSE 1 END ASC, "
                        +
                        "CASE WHEN po.status = com.iecms.entity.PurchaseOrder.PoStatus.RECEIVING THEN po.createdAt END ASC, "
                        +
                        "po.createdAt DESC")
        List<Object[]> findApprovedPOsWithTotalQty(
                        @Param("staffId") int staffId,
                        @Param("statuses") List<PurchaseOrder.PoStatus> statuses);

        // Lay ra po tuong ung kem theo supplier va staff
        @Query("SELECT po FROM PurchaseOrder po " +
                        "JOIN FETCH po.supplier " +
                        "LEFT JOIN FETCH po.receivedBy " +
                        "WHERE po.code = :code")
        Optional<PurchaseOrder> findByCodeWithSupplierAndReceiver(@Param("code") String code);

        // Task Pool: lấy danh sách PO ở trạng thái APPROVED chưa có nhân viên nhận kèm thống kê số lượng
        @Query("SELECT po.code, s.name, COALESCE(SUM(poi.expectedQty), 0), COUNT(poi.id), po.createdAt, u.fullName, u.email " +
                        "FROM PurchaseOrder po " +
                        "JOIN po.supplier s " +
                        "JOIN po.createdBy u " +
                        "LEFT JOIN PurchaseOrderItem poi ON poi.purchaseOrder = po " +
                        "WHERE po.status = com.iecms.entity.PurchaseOrder.PoStatus.APPROVED " +
                        "AND po.receivedBy IS NULL " +
                        "GROUP BY po.code, s.name, po.createdAt, u.fullName, u.email " +
                        "ORDER BY po.createdAt ASC")
        List<Object[]> findApprovedAndUnassignedWithStats();

        // ── ORDER LOG QUERIES ─────────────────────────────────────────────────────

        /**
         * Search POs for the Order Log with optional filters.
         * Action categories: "created-in" → PENDING; "approved" → APPROVED/RECEIVING;
         * "completed-in" → COMPLETED; "cancelled" → REJECTED; "pending" → PENDING.
         */
        @Query(value = "SELECT po FROM PurchaseOrder po " +
                        "JOIN FETCH po.supplier " +
                        "JOIN FETCH po.createdBy creator " +
                        "LEFT JOIN FETCH po.approvedBy approver " +
                        "LEFT JOIN FETCH po.receivedBy receiver " +
                        "WHERE (:startDate IS NULL OR po.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR po.createdAt <= :endDate) " +
                        "AND (:ticketCode IS NULL OR :ticketCode = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :ticketCode, '%'))) " +
                        "AND (:action IS NULL OR :action = '' OR " +
                        "  (:action = 'created-in' AND po.status = com.iecms.entity.PurchaseOrder.PoStatus.PENDING) OR " +
                        "  (:action = 'approved' AND po.status IN (com.iecms.entity.PurchaseOrder.PoStatus.APPROVED, com.iecms.entity.PurchaseOrder.PoStatus.RECEIVING)) OR " +
                        "  (:action = 'completed-in' AND po.status = com.iecms.entity.PurchaseOrder.PoStatus.COMPLETED) OR " +
                        "  (:action = 'cancelled' AND po.status = com.iecms.entity.PurchaseOrder.PoStatus.REJECTED) OR " +
                        "  (:action = 'pending' AND po.status = com.iecms.entity.PurchaseOrder.PoStatus.PENDING)) " +
                        "AND (:actor IS NULL OR :actor = '' OR " +
                        "  LOWER(creator.email) = LOWER(:actor) OR " +
                        "  LOWER(COALESCE(approver.email, '')) = LOWER(:actor) OR " +
                        "  LOWER(COALESCE(receiver.email, '')) = LOWER(:actor))",
                        countQuery = "SELECT COUNT(po) FROM PurchaseOrder po " +
                        "LEFT JOIN po.createdBy creator " +
                        "LEFT JOIN po.approvedBy approver " +
                        "LEFT JOIN po.receivedBy receiver " +
                        "WHERE (:startDate IS NULL OR po.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR po.createdAt <= :endDate) " +
                        "AND (:ticketCode IS NULL OR :ticketCode = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :ticketCode, '%'))) " +
                        "AND (:action IS NULL OR :action = '' OR " +
                        "  (:action = 'created-in' AND po.status = com.iecms.entity.PurchaseOrder.PoStatus.PENDING) OR " +
                        "  (:action = 'approved' AND po.status IN (com.iecms.entity.PurchaseOrder.PoStatus.APPROVED, com.iecms.entity.PurchaseOrder.PoStatus.RECEIVING)) OR " +
                        "  (:action = 'completed-in' AND po.status = com.iecms.entity.PurchaseOrder.PoStatus.COMPLETED) OR " +
                        "  (:action = 'cancelled' AND po.status = com.iecms.entity.PurchaseOrder.PoStatus.REJECTED) OR " +
                        "  (:action = 'pending' AND po.status = com.iecms.entity.PurchaseOrder.PoStatus.PENDING)) " +
                        "AND (:actor IS NULL OR :actor = '' OR " +
                        "  LOWER(creator.email) = LOWER(:actor) OR " +
                        "  LOWER(COALESCE(approver.email, '')) = LOWER(:actor) OR " +
                        "  LOWER(COALESCE(receiver.email, '')) = LOWER(:actor))")
        Page<PurchaseOrder> searchForOrderLog(
                        @Param("startDate") java.time.LocalDateTime startDate,
                        @Param("endDate") java.time.LocalDateTime endDate,
                        @Param("ticketCode") String ticketCode,
                        @Param("action") String action,
                        @Param("actor") String actor,
                        Pageable pageable);

        /** Count POs by status for KPI cards on Order Log page */
        @Query("SELECT po.status, COUNT(po) FROM PurchaseOrder po " +
                        "WHERE po.createdAt >= :startDate AND po.createdAt <= :endDate " +
                        "GROUP BY po.status")
        List<Object[]> countByStatusInPeriod(
                        @Param("startDate") java.time.LocalDateTime startDate,
                        @Param("endDate") java.time.LocalDateTime endDate);

        // Đếm số lượng đơn nhập (PO) thành công trong ngày hôm nay
        @Query(value = "SELECT COUNT(*) FROM purchase_orders WHERE status = 'COMPLETED' AND DATE(created_at) = CURDATE()", nativeQuery = true)
        long countPoCompletedToday();

        //lấy danh sách đơn mới nhất của user đang đăng nhập, kèm theo số lượng SKU bên trong:
        @Query("SELECT po.code, po.supplier.name, po.createdAt, po.status, COALESCE(SUM(poi.expectedQty), 0) " +
                "FROM PurchaseOrder po LEFT JOIN PurchaseOrderItem poi ON poi.purchaseOrder = po " +
                "WHERE po.createdBy.email = :email " +
                "GROUP BY po.id, po.code, po.supplier.name, po.createdAt, po.status " +
                "ORDER BY po.createdAt DESC")
        List<Object[]> findRecentPOsByCreator(@Param("email") String email, org.springframework.data.domain.Pageable pageable);

        @Query(value = "SELECT po FROM PurchaseOrder po " +
                "JOIN FETCH po.supplier " +
                "JOIN FETCH po.receivedBy u " +
                "LEFT JOIN FETCH po.createdBy " +
                "LEFT JOIN FETCH po.approvedBy " +
                "WHERE u.id = :userId",
                countQuery = "SELECT COUNT(po) FROM PurchaseOrder po WHERE po.receivedBy.id = :userId")
        Page<PurchaseOrder> findAllByReceivedByIdPaged(@Param("userId") int userId, Pageable pageable);

        @Query(value = "SELECT po FROM PurchaseOrder po " +
                "JOIN FETCH po.supplier s " +
                "JOIN FETCH po.receivedBy u " +
                "LEFT JOIN FETCH po.createdBy " +
                "LEFT JOIN FETCH po.approvedBy " +
                "WHERE u.id = :userId " +
                "AND (:query IS NULL OR :query = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(s.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                "AND (:status IS NULL OR po.status = :status) " +
                "AND (:startDate IS NULL OR po.createdAt >= :startDate) " +
                "AND (:endDate IS NULL OR po.createdAt <= :endDate)",
                countQuery = "SELECT COUNT(po) FROM PurchaseOrder po " +
                        "WHERE po.receivedBy.id = :userId " +
                        "AND (:query IS NULL OR :query = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(po.supplier.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                        "AND (:status IS NULL OR po.status = :status) " +
                        "AND (:startDate IS NULL OR po.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR po.createdAt <= :endDate)")
        Page<PurchaseOrder> findByFiltersAndReceivedById(@Param("query") String searchQuery,
                                                         @Param("status") PurchaseOrder.PoStatus status,
                                                         @Param("startDate") LocalDateTime startDate,
                                                         @Param("endDate") LocalDateTime endDate,
                                                         @Param("userId") int id,
                                                         Pageable pageable);
}
