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

@Query("SELECT po.code, s.name, COALESCE(SUM(poi.expectedQty), 0), COUNT(poi.id), po.createdAt, u.fullName, po.status " +
        "FROM PurchaseOrder po " +
        "JOIN po.supplier s " +
        "JOIN po.createdBy u " +
        "LEFT JOIN po.receivedBy r " +
        "LEFT JOIN PurchaseOrderItem poi ON poi.purchaseOrder = po " +
        "WHERE ((:staffId IS NULL AND r IS NULL) OR r.id = :staffId) " +
        "AND po.status in :statuses " +
        "GROUP BY po.code, s.name, po.createdAt, u.fullName, po.status " +
        "ORDER BY po.createdAt ASC")
List<Object[]> findApprovedPOsWithStats(
        @Param("staffId") Integer staffId,
        @Param("statuses") List<PurchaseOrder.PoStatus> statuses);

        // Lay ra po tuong ung kem theo supplier va staff
        @Query("SELECT po FROM PurchaseOrder po " +
                        "JOIN FETCH po.supplier " +
                        "LEFT JOIN FETCH po.receivedBy " +
                        "WHERE po.code = :code")
        Optional<PurchaseOrder> findByCodeWithSupplierAndReceiver(@Param("code") String code);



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

        // Đếm đơn lỗi/hủy (REJECTED hoặc CANCELED) của một user cụ thể — dùng cho thẻ KPI dashboard
        @Query("SELECT COUNT(po) FROM PurchaseOrder po " +
               "WHERE po.createdBy.email = :email " +
               "AND po.status IN :statuses")
        long countErrorOrdersByCreator(@Param("email") String email, @Param("statuses") List<PurchaseOrder.PoStatus> statuses);

        // Thống kê tổng hàng đã nhập gộp theo supplier (chỉ tính PO đã hoàn tất - COMPLETED)
        @Query(value =
               "SELECT po.supplier_id, COUNT(DISTINCT po.id), " +
               "COALESCE(SUM(poi.accepted_qty), 0), COALESCE(SUM(poi.defective_qty), 0) " +
               "FROM purchase_orders po " +
               "LEFT JOIN purchase_order_items poi ON poi.purchase_order_id = po.id " +
               "WHERE po.status = 'COMPLETED' " +
               "GROUP BY po.supplier_id",
               nativeQuery = true)
        List<Object[]> findCompletedStatsGroupedBySupplier();

        // Kiểm tra tài khoản có PO đang chạy (chưa hoàn tất / hủy) — dùng để chặn thay đổi role
        @Query("SELECT COUNT(po) FROM PurchaseOrder po " +
               "WHERE po.createdBy.id = :userId " +
               "AND po.status NOT IN :statuses")
        long countActivePosByCreatorId(@Param("userId") int userId, @Param("statuses") List<PurchaseOrder.PoStatus> statuses);
}


