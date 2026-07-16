package com.iecms.repository;

import com.iecms.entity.InventoryCheck;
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
public interface InventoryCheckRepository extends JpaRepository<InventoryCheck, Integer> {

        /**
         * Tìm phiếu kiểm kê theo code đơn SO (dành cho SOService báo thiếu hàng).
         * Dùng notes LIKE để tìm vì referenceSoCode đã bị xóa khỏi schema mới.
         */
        @Query("SELECT ic FROM InventoryCheck ic WHERE ic.notes LIKE %:soCode%")
        List<InventoryCheck> findByReferenceSoCode(@Param("soCode") String soCode);

        @Query("SELECT ic FROM InventoryCheck ic " +
                        "LEFT JOIN FETCH ic.assignedStaff " +
                        "WHERE ic.code = :code")
        Optional<InventoryCheck> findByCodeWithStaff(@Param("code") String code);
        InventoryCheck findByCode(String code);

        /**
         * Tìm kiếm + lọc phân trang danh sách phiếu kiểm kê (Header-Item architecture).
         * Không JOIN FETCH items ở đây vì phân trang sẽ dùng countQuery riêng.
         */
        @Query(value = "SELECT ic FROM InventoryCheck ic " +
                        "LEFT JOIN FETCH ic.createdBy u " +
                        "WHERE (:keyword IS NULL OR :keyword = '' " +
                        "   OR LOWER(ic.code) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
                        "   OR LOWER(CAST(ic.type AS string)) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                        "AND (:status IS NULL OR ic.status = :status) " +
                        "AND (:startDate IS NULL OR ic.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR ic.createdAt <= :endDate) " +
                        "ORDER BY CASE ic.status " +
                        "  WHEN com.iecms.entity.InventoryCheck.CheckStatus.REVIEWING THEN 1 " +
                        "  WHEN com.iecms.entity.InventoryCheck.CheckStatus.PENDING THEN 2 " +
                        "  WHEN com.iecms.entity.InventoryCheck.CheckStatus.COUNTING THEN 3 " +
                        "  WHEN com.iecms.entity.InventoryCheck.CheckStatus.COMPLETED THEN 4 " +
                        "  WHEN com.iecms.entity.InventoryCheck.CheckStatus.CANCELED THEN 5 " +
                        "  ELSE 6 END ASC, ic.createdAt DESC", 
               countQuery = "SELECT COUNT(ic) FROM InventoryCheck ic " +
                                        "WHERE (:keyword IS NULL OR :keyword = '' " +
                                        "   OR LOWER(ic.code) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                                        "AND (:status IS NULL OR ic.status = :status) " +
                                        "AND (:startDate IS NULL OR ic.createdAt >= :startDate) " +
                                        "AND (:endDate IS NULL OR ic.createdAt <= :endDate)")
        Page<InventoryCheck> searchChecks(
                        @Param("keyword") String keyword,
                        @Param("status") InventoryCheck.CheckStatus status,
                        @Param("startDate") LocalDateTime startDate,
                        @Param("endDate") LocalDateTime endDate,
                        Pageable pageable);

//        @Query("SELECT ic FROM InventoryCheck ic " +
//                        "LEFT JOIN FETCH ic.assignedStaff " +
//                        "WHERE ic.status IN (:statuses) " +
//                        "AND (ic.assignedStaff.id = :staffId OR ic.assignedStaff IS NULL) " +
//                        "ORDER BY ic.createdAt DESC")
//        List<InventoryCheck> findActiveChecksForStaff(
//                        @Param("staffId") int staffId,
//                        @Param("statuses") List<InventoryCheck.CheckStatus> statuses);
            @Query("SELECT ic FROM InventoryCheck ic " +
                        "LEFT JOIN FETCH ic.assignedStaff " +
                        "WHERE ic.status IN (:statuses) " +
                        "AND (ic.assignedStaff.id = :staffId) " +
                        "ORDER BY ic.createdAt DESC")
        List<InventoryCheck> findActiveChecksForStaff(
                        @Param("staffId") int staffId,
                        @Param("statuses") List<InventoryCheck.CheckStatus> statuses);


   
    /**
     * Tải toàn bộ chi tiết phiếu kiểm kê và các mối quan hệ lazy-loaded liên quan (Sku, Product, Color, Size, StorageZone, Category).
     * Giải pháp này loại bỏ lỗi N+1 queries và ngăn ngừa LazyInitializationException.
     */
    @Query("SELECT ic FROM InventoryCheck ic " +
            "LEFT JOIN FETCH ic.createdBy " +
            "LEFT JOIN FETCH ic.assignedStaff " +
            "LEFT JOIN FETCH ic.items items " +
            "LEFT JOIN FETCH items.sku sku " +
            "LEFT JOIN FETCH sku.product " +
            "LEFT JOIN FETCH sku.color " +
            "LEFT JOIN FETCH sku.size " +
            "LEFT JOIN FETCH items.storageZone " +
            "LEFT JOIN FETCH items.category " +
            "WHERE ic.code = :code")
    Optional<InventoryCheck> findByCodeWithDetails(@Param("code") String code);

    /**
     * Tìm kiếm + lọc phân trang danh sách phiếu kiểm kê dành riêng cho Staff được phân công.
     */
    @Query(value = "SELECT ic FROM InventoryCheck ic " +
            "LEFT JOIN FETCH ic.createdBy u " +
            "WHERE ic.assignedStaff.id = :staffId " +
            "AND (:keyword IS NULL OR :keyword = '' " +
            "   OR LOWER(ic.code) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "AND (ic.status in :status) " +
            "AND (:type IS NULL OR ic.type = :type) " +
            "AND (:startDate IS NULL OR ic.createdAt >= :startDate) " +
            "AND (:endDate IS NULL OR ic.createdAt <= :endDate) " +
            "ORDER BY ic.createdAt DESC",
            countQuery = "SELECT COUNT(ic) FROM InventoryCheck ic " +
                    "WHERE ic.assignedStaff.id = :staffId " +
                    "AND (:keyword IS NULL OR :keyword = '' " +
                    "   OR LOWER(ic.code) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                    "AND (ic.status in :status) " +
                    "AND (:type IS NULL OR ic.type = :type) " +
                    "AND (:startDate IS NULL OR ic.createdAt >= :startDate) " +
                    "AND (:endDate IS NULL OR ic.createdAt <= :endDate)")
    Page<InventoryCheck> searchChecksForStaff(
            @Param("staffId") int staffId,
            @Param("keyword") String keyword,
            @Param("status") List<InventoryCheck.CheckStatus> status,
            @Param("type") InventoryCheck.CheckType type,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate,
            Pageable pageable);

    @Query("SELECT ic FROM InventoryCheck ic " +
            "WHERE ic.status IN (:statuses) " +
            "ORDER BY ic.createdAt DESC")
    List<InventoryCheck> findAllPendingChecks(
            @Param("statuses") List<InventoryCheck.CheckStatus> statuses);
}
