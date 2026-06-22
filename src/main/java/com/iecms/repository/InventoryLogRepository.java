package com.iecms.repository;

import com.iecms.entity.InventoryLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface InventoryLogRepository extends JpaRepository<InventoryLog, Integer> {
        @Query("SELECT il FROM InventoryLog il " +
                        "JOIN FETCH il.performedBy u " +
                        "WHERE il.sku.id = :skuId " +
                        "ORDER BY il.createdAt DESC " +
                        "LIMIT 5")
        List<InventoryLog> findTop5BySkuId(@Param("skuId") int skuId);

        @Query(value = """
                        SELECT il.sku_id, SUM(il.stock_before - il.stock_after)
                        FROM inventory_logs il
                        INNER JOIN skus s ON s.id = il.sku_id AND s.is_active = 1
                        WHERE il.adjust_src = 'SO'
                          AND il.change_type = 'DECREASE'
                          AND il.created_at >= DATE_SUB(NOW(), INTERVAL 90 DAY)
                        GROUP BY il.sku_id
                        """, nativeQuery = true)
        List<Object[]> findSoldQtyForAllActiveSkusLast90Days();

        @Query(value = "SELECT MONTH(created_at) AS month, YEAR(created_at) AS year, change_type AS changeType, SUM(ABS(stock_after - stock_before)) AS totalQuantity "
                        +
                        "FROM inventory_logs " +
                        "WHERE created_at >= :startDate AND adjust_src IN ('PO', 'SO')" + // chir lấy SO với PO
                        "GROUP BY YEAR(created_at), MONTH(created_at), change_type " +
                        "ORDER BY YEAR(created_at) ASC, MONTH(created_at) ASC", nativeQuery = true)
        List<Object[]> getMonthlyImportExportData(@Param("startDate") java.time.LocalDateTime startDate);

        @Query("SELECT il FROM InventoryLog il " +
                        "JOIN FETCH il.sku s " +
                        "JOIN FETCH s.product p " +
                        "JOIN FETCH s.color c " +
                        "JOIN FETCH s.size sz " +
                        "LEFT JOIN FETCH s.storageZone zone " +
                        "JOIN FETCH il.performedBy u " +
                        "WHERE (:skuQuery IS NULL OR :skuQuery = '' OR LOWER(s.code) LIKE LOWER(CONCAT('%', :skuQuery, '%')) OR LOWER(p.name) LIKE LOWER(CONCAT('%', :skuQuery, '%'))) "
                        +
                        "AND (:startDate IS NULL OR il.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR il.createdAt <= :endDate) " +
                        "AND (:isAdjustSrcsEmpty = true OR il.adjustSrc IN :adjustSrcs) " +
                        "AND (:actor IS NULL OR :actor = '' OR LOWER(u.email) = LOWER(:actor) OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :actor, '%'))) "
                        +
                        "AND (:refCode IS NULL OR :refCode = '' OR LOWER(il.referenceCode) LIKE LOWER(CONCAT('%', :refCode, '%')))")
        Page<InventoryLog> searchLogs(@Param("skuQuery") String skuQuery,
                        @Param("startDate") java.time.LocalDateTime startDate,
                        @Param("endDate") java.time.LocalDateTime endDate,
                        @Param("adjustSrcs") List<InventoryLog.AdjustSrc> adjustSrcs,
                        @Param("isAdjustSrcsEmpty") boolean isAdjustSrcsEmpty,
                        @Param("actor") String actor,
                        @Param("refCode") String refCode,
                        Pageable pageable);

        @Query("SELECT il.adjustSrc, il.changeType, COUNT(il), SUM(ABS(il.stockAfter - il.stockBefore)) " +
                        "FROM InventoryLog il " +
                        "JOIN il.sku s " +
                        "JOIN s.product p " +
                        "JOIN il.performedBy u " +
                        "WHERE (:skuQuery IS NULL OR :skuQuery = '' OR LOWER(s.code) LIKE LOWER(CONCAT('%', :skuQuery, '%')) OR LOWER(p.name) LIKE LOWER(CONCAT('%', :skuQuery, '%'))) "
                        +
                        "AND (:startDate IS NULL OR il.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR il.createdAt <= :endDate) " +
                        "AND (:isAdjustSrcsEmpty = true OR il.adjustSrc IN :adjustSrcs) " +
                        "AND (:actor IS NULL OR :actor = '' OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :actor, '%')) OR LOWER(u.email) LIKE LOWER(CONCAT('%', :actor, '%'))) "
                        +
                        "AND (:refCode IS NULL OR :refCode = '' OR LOWER(il.referenceCode) LIKE LOWER(CONCAT('%', :refCode, '%'))) "
                        +
                        "GROUP BY il.adjustSrc, il.changeType")
        List<Object[]> getFilteredLogKpis(@Param("skuQuery") String skuQuery,
                        @Param("startDate") java.time.LocalDateTime startDate,
                        @Param("endDate") java.time.LocalDateTime endDate,
                        @Param("adjustSrcs") List<InventoryLog.AdjustSrc> adjustSrcs,
                        @Param("isAdjustSrcsEmpty") boolean isAdjustSrcsEmpty,
                        @Param("actor") String actor,
                        @Param("refCode") String refCode);

        @Query("SELECT MAX(il.createdAt) FROM InventoryLog il WHERE il.referenceCode = :code")
        java.time.LocalDateTime findLatestLogDateByRefCode(@Param("code") String code);

}
