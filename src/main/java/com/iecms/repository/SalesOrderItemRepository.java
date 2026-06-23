package com.iecms.repository;

import com.iecms.entity.SalesOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.*;

public interface SalesOrderItemRepository extends JpaRepository<SalesOrderItem, Integer> {
    @Query("SELECT COALESCE(SUM(soi.orderedQty), 0) " +
            "FROM SalesOrderItem soi " +
            "WHERE soi.salesOrder.status IN ('APPROVED', 'PICKING', 'PICKED') " +
            "AND soi.sku.id = :skuId")
    int findCommittedQtyBySkuId(@Param("skuId") int skuId);
    @Query("SELECT soi.sku.id, COALESCE(SUM(soi.orderedQty), 0) " +
            "FROM SalesOrderItem soi " +
            "WHERE soi.salesOrder.status IN ('APPROVED', 'PICKING', 'PICKED') " +
            "AND soi.sku.id IN :skuIds " +
            "GROUP BY soi.sku.id")
    List<Object[]> findCommittedQuantitiesBySkuIds(@Param("skuIds") List<Integer> skuIds);

    // Tính tổng (Số lượng * Đơn giá) của tất cả đơn hàng trong tháng hiện tại
    // Bỏ qua các đơn bị lỗi (EXCEPTION) hoặc bị từ chối (REJECTED)
    @Query(value = "SELECT SUM(ordered_qty * price) " +
            "FROM sales_order_items i " +
            "JOIN sales_orders s ON i.sales_order_id = s.id " +
            "WHERE MONTH(s.created_at) = MONTH(CURRENT_DATE()) " +
            "  AND YEAR(s.created_at) = YEAR(CURRENT_DATE()) " +
            "  AND s.status NOT IN ('REJECTED', 'EXCEPTION')",
            nativeQuery = true)
    java.math.BigDecimal calculateTotalTransactionThisMonth();
}
