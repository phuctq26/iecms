package com.iecms.repository;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.SalesOrder;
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
            "WHERE (:query IS NULL OR :query = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(so.partner.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
            "AND (:status IS NULL OR so.status = :status) " +
            "AND (:startDate IS NULL OR so.createdAt >= :startDate) " +
            "AND (:endDate IS NULL OR so.createdAt <= :endDate)",
            countQuery = "SELECT COUNT(so) FROM SalesOrder so " +
                    "WHERE (:query IS NULL OR :query = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(so.partner.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                    "AND (:status IS NULL OR so.status = :status) " +
                    "AND (:startDate IS NULL OR so.createdAt >= :startDate) " +
                    "AND (:endDate IS NULL OR so.createdAt <= :endDate)")
    Page<SalesOrder> findByFilters(@Param("query") String searchQuery,
                                   @Param("status") SalesOrder.SoStatus status,
                                   @Param("startDate") LocalDateTime startDate,
                                   @Param("endDate") LocalDateTime endDate,
                                   Pageable pageable);

        java.util.List<SalesOrder> findByPickedByIdAndStatusIn(int pickedById,
                        java.util.List<SalesOrder.SoStatus> statuses);

        @Query("SELECT so FROM SalesOrder so JOIN FETCH so.partner LEFT JOIN FETCH so.pickedBy WHERE so.code = :code")
        java.util.Optional<SalesOrder> findByCodeWithDetails(@Param("code") String code);

        @Query("SELECT so FROM SalesOrder so JOIN FETCH so.partner JOIN FETCH so.createdBy LEFT JOIN FETCH so.pickedBy WHERE so.code = :code")
        Optional<SalesOrder> findByCodeWithPartnerAndCreatorAndPicker(@Param("code") String code);

        @Query(value = "SELECT so FROM SalesOrder so " +
                        "JOIN FETCH so.partner " +
                        "JOIN FETCH so.createdBy creator " +
                        "LEFT JOIN FETCH so.approvedBy approver " +
                        "LEFT JOIN FETCH so.pickedBy picker " +
                        "WHERE (:startDate IS NULL OR so.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR so.createdAt <= :endDate) " +
                        "AND (:ticketCode IS NULL OR :ticketCode = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :ticketCode, '%'))) " +
                        "AND (:action IS NULL OR :action = '' OR " +
                        "  (:action = 'created-out' AND so.status = com.iecms.entity.SalesOrder.SoStatus.PENDING) OR " +
                        "  (:action = 'approved' AND so.status IN (com.iecms.entity.SalesOrder.SoStatus.APPROVED, com.iecms.entity.SalesOrder.SoStatus.PICKING, com.iecms.entity.SalesOrder.SoStatus.PICKED)) OR " +
                        "  (:action = 'completed-out' AND so.status = com.iecms.entity.SalesOrder.SoStatus.COMPLETED) OR " +
                        "  (:action = 'cancelled' AND so.status IN (com.iecms.entity.SalesOrder.SoStatus.REJECTED)) OR " +
                        "  (:action = 'pending' AND so.status = com.iecms.entity.SalesOrder.SoStatus.PENDING)) " +
                        "AND (:actor IS NULL OR :actor = '' OR " +
                        "  LOWER(creator.email) = LOWER(:actor) OR " +
                        "  LOWER(COALESCE(approver.email, '')) = LOWER(:actor) OR " +
                        "  LOWER(COALESCE(picker.email, '')) = LOWER(:actor))",
                        countQuery = "SELECT COUNT(so) FROM SalesOrder so " +
                        "LEFT JOIN so.createdBy creator " +
                        "LEFT JOIN so.approvedBy approver " +
                        "LEFT JOIN so.pickedBy picker " +
                        "WHERE (:startDate IS NULL OR so.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR so.createdAt <= :endDate) " +
                        "AND (:ticketCode IS NULL OR :ticketCode = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :ticketCode, '%'))) " +
                        "AND (:action IS NULL OR :action = '' OR " +
                        "  (:action = 'created-out' AND so.status = com.iecms.entity.SalesOrder.SoStatus.PENDING) OR " +
                        "  (:action = 'approved' AND so.status IN (com.iecms.entity.SalesOrder.SoStatus.APPROVED, com.iecms.entity.SalesOrder.SoStatus.PICKING, com.iecms.entity.SalesOrder.SoStatus.PICKED)) OR " +
                        "  (:action = 'completed-out' AND so.status = com.iecms.entity.SalesOrder.SoStatus.COMPLETED) OR " +
                        "  (:action = 'cancelled' AND so.status IN (com.iecms.entity.SalesOrder.SoStatus.REJECTED)) OR " +
                        "  (:action = 'pending' AND so.status = com.iecms.entity.SalesOrder.SoStatus.PENDING)) " +
                        "AND (:actor IS NULL OR :actor = '' OR " +
                        "  LOWER(creator.email) = LOWER(:actor) OR " +
                        "  LOWER(COALESCE(approver.email, '')) = LOWER(:actor) OR " +
                        "  LOWER(COALESCE(picker.email, '')) = LOWER(:actor))")
        Page<SalesOrder> searchForOrderLog(
                        @Param("startDate") LocalDateTime startDate,
                        @Param("endDate") LocalDateTime endDate,
                        @Param("ticketCode") String ticketCode,
                        @Param("action") String action,
                        @Param("actor") String actor,
                        Pageable pageable);

        @Query("SELECT so.status, COUNT(so) FROM SalesOrder so " +
                        "WHERE so.createdAt >= :startDate AND so.createdAt <= :endDate " +
                        "GROUP BY so.status")
        List<Object[]> countByStatusInPeriod(
                        @Param("startDate") LocalDateTime startDate,
                        @Param("endDate") LocalDateTime endDate);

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
            "AND (:status IS NULL OR so.status = :status) " +
            "AND (:startDate IS NULL OR so.createdAt >= :startDate) " +
            "AND (:endDate IS NULL OR so.createdAt <= :endDate)",
            countQuery = "SELECT COUNT(so) FROM SalesOrder so " +
                    "WHERE so.createdBy.id = :userId " +
                    "AND (:query IS NULL OR :query = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(so.partner.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                    "AND (:status IS NULL OR so.status = :status) " +
                    "AND (:startDate IS NULL OR so.createdAt >= :startDate) " +
                    "AND (:endDate IS NULL OR so.createdAt <= :endDate)")
    Page<SalesOrder> findByFiltersAndCreatedById(@Param("query") String query,
                                                 @Param("status") SalesOrder.SoStatus status,
                                                 @Param("startDate") LocalDateTime startDate,
                                                 @Param("endDate") LocalDateTime endDate,
                                                 @Param("userId") int userId,
                                                 Pageable pageable);

    // Đếm số lượng đơn xuất (SO) thành công trong ngày hôm nay
    @Query(value = "SELECT COUNT(*) FROM sales_orders WHERE status = 'COMPLETED' AND DATE(created_at) = CURDATE()", nativeQuery = true)
    long countSoCompletedToday();

    //để lấy danh sách đơn mới nhất của user đang đăng nhập, kèm theo số lượng SKU bên trong:
    @Query("SELECT so.code, so.partner.name, so.createdAt, so.status, COALESCE(SUM(soi.orderedQty), 0) " +
            "FROM SalesOrder so LEFT JOIN SalesOrderItem soi ON soi.salesOrder = so " +
            "WHERE so.createdBy.email = :email " +
            "GROUP BY so.id, so.code, so.partner.name, so.createdAt, so.status " +
            "ORDER BY so.createdAt DESC")
    List<Object[]> findRecentSOsByCreator(@Param("email") String email, org.springframework.data.domain.Pageable pageable);

    Optional<SalesOrder> findByCode(String code);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.transaction.annotation.Transactional
    @Query(value = "UPDATE sales_orders SET status = 'REJECTED' WHERE status = 'EXCEPTION'", nativeQuery = true)
    int fixExceptionStatuses();

    @Query(value = "SELECT so FROM SalesOrder so " +
            "JOIN FETCH so.partner " +
            "JOIN FETCH so.pickedBy u " +
            "LEFT JOIN FETCH so.createdBy " +
            "LEFT JOIN FETCH so.approvedBy " +
            "WHERE u.id = :userId",
            countQuery = "SELECT COUNT(so) FROM SalesOrder so WHERE so.pickedBy.id = :userId")
    Page<SalesOrder> findAllByPickedByIdPaged(@Param("userId") int id, Pageable pageable);

    @Query(value = "SELECT so FROM SalesOrder so " +
            "JOIN FETCH so.partner p " +
            "JOIN FETCH so.pickedBy u " +
            "LEFT JOIN FETCH so.createdBy " +
            "LEFT JOIN FETCH so.approvedBy " +
            "WHERE u.id = :userId " +
            "AND (:query IS NULL OR :query = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
            "AND (:status IS NULL OR so.status = :status) " +
            "AND (:startDate IS NULL OR so.createdAt >= :startDate) " +
            "AND (:endDate IS NULL OR so.createdAt <= :endDate)",
            countQuery = "SELECT COUNT(so) FROM SalesOrder so " +
                    "WHERE so.pickedBy.id = :userId " +
                    "AND (:query IS NULL OR :query = '' OR LOWER(so.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(so.partner.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                    "AND (:status IS NULL OR so.status = :status) " +
                    "AND (:startDate IS NULL OR so.createdAt >= :startDate) " +
                    "AND (:endDate IS NULL OR so.createdAt <= :endDate)")
    Page<SalesOrder> findByFiltersAndPickedById(@Param("query") String searchQuery,
                                                @Param("status") SalesOrder.SoStatus status,
                                                @Param("startDate") LocalDateTime startDate,
                                                @Param("endDate") LocalDateTime endDate,
                                                @Param("userId") int id,
                                                Pageable pageable);

    // Truy vấn lấy danh sách SO dùng chung (cho Task Pool hoặc Staff List)
    @Query("SELECT so.code, so.partner.name, COALESCE(SUM(soi.orderedQty), 0), COUNT(soi.id), so.createdAt, u.fullName, so.status " +
            "FROM SalesOrder so " +
            "JOIN so.partner p " +
            "JOIN so.createdBy u " +
            "LEFT JOIN SalesOrderItem soi ON soi.salesOrder = so " +
            "WHERE (:staffId IS NULL AND so.pickedBy IS NULL OR so.pickedBy.id = :staffId) " +
            "AND so.status in :statuses " +
            "GROUP BY so.code, so.partner.name, so.createdAt, u.fullName, so.status " +
            "ORDER BY so.createdAt ASC")
    List<Object[]> findApprovedSOsWithStats(
            @Param("staffId") Integer staffId,
            @Param("statuses") List<SalesOrder.SoStatus> statuses);
}