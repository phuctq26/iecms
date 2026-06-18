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
            INNER JOIN skus s ON s.id = il.sku_id AND s.is_active = 1
            WHERE il.adjust_src = 'SO'
              AND il.change_type = 'DECREASE'
              AND il.created_at >= DATE_SUB(NOW(), INTERVAL 90 DAY)
            GROUP BY il.sku_id
            """, nativeQuery = true)
    List<Object[]> findSoldQtyForAllActiveSkusLast90Days();

    @Query(value = "SELECT MONTH(created_at) AS month, YEAR(created_at) AS year, change_type AS changeType, SUM(ABS(stock_after - stock_before)) AS totalQuantity " +
            "FROM inventory_logs " +
            "WHERE created_at >= :startDate AND adjust_src IN ('PO', 'SO')" +  //chir lấy SO với PO
            "GROUP BY YEAR(created_at), MONTH(created_at), change_type " +
            "ORDER BY YEAR(created_at) ASC, MONTH(created_at) ASC", nativeQuery = true)
    List<Object[]> getMonthlyImportExportData(@Param("startDate") java.time.LocalDateTime startDate);
}
