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

    // Đếm đơn lỗi/hủy (REJECTED hoặc CANCELED) của một user cụ thể — dùng cho thẻ KPI dashboard
    @Query("SELECT COUNT(so) FROM SalesOrder so " +
           "WHERE so.createdBy.email = :email " +
           "AND so.status IN :statuses")
    long countErrorOrdersByCreator(@Param("email") String email, @Param("statuses") List<SalesOrder.SoStatus> statuses);

    // Kiểm tra tài khoản có SO đang chạy với tư cách người tạo — dùng để chặn thay đổi role
    @Query("SELECT COUNT(so) FROM SalesOrder so " +
           "WHERE so.createdBy.id = :userId " +
           "AND so.status NOT IN :statuses")
    long countActiveSosByCreatorId(@Param("userId") int userId, @Param("statuses") List<SalesOrder.SoStatus> statuses);

    // Kiểm tra tài khoản có SO đang nhặt hàng — dùng để chặn thay đổi role (warehouse staff)
    @Query("SELECT COUNT(so) FROM SalesOrder so " +
           "WHERE so.pickedBy.id = :userId " +
           "AND so.status IN :statuses")
    long countActiveSosByPickerId(@Param("userId") int userId, @Param("statuses") List<SalesOrder.SoStatus> statuses);

    // Thống kê SO COMPLETED gộp theo partner — [partnerId, soCount, totalItemsSold]
    @Query(value =
           "SELECT so.partner_id, COUNT(DISTINCT so.id), " +
           "COALESCE(SUM(soi.ordered_qty), 0) " +
           "FROM sales_orders so " +
           "LEFT JOIN sales_order_items soi ON soi.sales_order_id = so.id " +
           "WHERE so.status = 'COMPLETED' " +
           "GROUP BY so.partner_id",
           nativeQuery = true)
    List<Object[]> findCompletedStatsGroupedByPartner();
}