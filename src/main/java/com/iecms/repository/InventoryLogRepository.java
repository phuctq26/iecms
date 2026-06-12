package com.iecms.repository;

import com.iecms.entity.InventoryLog;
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
            WHERE il.sku_id IN :skuIds
              AND il.adjust_src = 'SO'
              AND il.change_type = 'DECREASE'
              AND il.created_at >= DATE_SUB(NOW(), INTERVAL 90 DAY)
            GROUP BY il.sku_id
            """, nativeQuery = true)
    List<Object[]> findSoldQtyBySkuIdsLast90Days(@Param("skuIds") List<Integer> skuIds);

    @Query(value = """
            SELECT COALESCE(AVG(sub.total_sold), 0)
            FROM (
                SELECT il.sku_id, SUM(il.stock_before - il.stock_after) AS total_sold
                FROM inventory_logs il
                INNER JOIN skus s ON s.id = il.sku_id AND s.is_active = 1
                WHERE il.adjust_src = 'SO'
                  AND il.change_type = 'DECREASE'
                  AND il.created_at >= DATE_SUB(NOW(), INTERVAL 90 DAY)
                GROUP BY il.sku_id
            ) AS sub
            """, nativeQuery = true)
    Double findGlobalAverageSoldQtyLast90Days();

    @Query(value = "SELECT MONTH(created_at) AS month, YEAR(created_at) AS year, change_type AS changeType, SUM(ABS(stock_after - stock_before)) AS totalQuantity " +
            "FROM inventory_logs " +
            "WHERE created_at >= :startDate " +
            "GROUP BY YEAR(created_at), MONTH(created_at), change_type " +
            "ORDER BY YEAR(created_at) ASC, MONTH(created_at) ASC", nativeQuery = true)
    List<Object[]> getMonthlyImportExportData(@Param("startDate") java.time.LocalDateTime startDate);
}
