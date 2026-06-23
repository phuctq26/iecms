package com.iecms.repository;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.PurchaseOrderItem;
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
                "JOIN FETCH po.createdBy u " +
                "WHERE u.id = :userId",
                countQuery = "SELECT COUNT(po) FROM PurchaseOrder po WHERE po.createdBy.id = :userId")
        Page<PurchaseOrder> findAllByCreatedByIdPaged(@Param("userId") int userId, Pageable pageable);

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

        @Query(value = "SELECT po FROM PurchaseOrder po " +
                "JOIN FETCH po.supplier s " +
                "JOIN FETCH po.createdBy u " +
                "WHERE u.id = :userId " +
                "AND (:query IS NULL OR :query = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(s.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                "AND (:status IS NULL OR po.status = :status)",
                countQuery = "SELECT COUNT(po) FROM PurchaseOrder po " +
                        "WHERE po.createdBy.id = :userId " +
                        "AND (:query IS NULL OR :query = '' OR LOWER(po.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(po.supplier.name) LIKE LOWER(CONCAT('%', :query, '%'))) " +
                        "AND (:status IS NULL OR po.status = :status)")
        Page<PurchaseOrder> findByFiltersAndCreatedById(@Param("query") String query,
                                                        @Param("status") PurchaseOrder.PoStatus status,
                                                        @Param("userId") int userId,
                                                        Pageable pageable);

        Optional<PurchaseOrder> findByCode(String code);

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

        // Đếm PO đã hoàn thành (nhập thành công) trong ngày hôm nay
        @Query(value = "SELECT COUNT(id) FROM purchase_orders WHERE status = 'COMPLETED' AND DATE(created_at) = CURRENT_DATE()", nativeQuery = true)
        long countPoCompletedToday();
}
