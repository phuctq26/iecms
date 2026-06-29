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

    @Query("SELECT soi FROM SalesOrderItem soi JOIN FETCH soi.sku s LEFT JOIN FETCH s.product LEFT JOIN FETCH s.size LEFT JOIN FETCH s.color LEFT JOIN FETCH s.storageZone WHERE soi.salesOrder.code = :soCode")
    List<SalesOrderItem> findBySOCodeWithFullSku(@Param("soCode") String soCode);

    // Tính tổng tiền giao dịch (của các đơn SO đã hoàn thành) trong tháng hiện tại
    @Query(value = "SELECT SUM(soi.price * soi.ordered_qty) " +
            "FROM sales_order_items soi " +
            "JOIN sales_orders so ON soi.sales_order_id = so.id " +
            "WHERE so.status = 'COMPLETED' " +
            "AND MONTH(so.created_at) = MONTH(CURDATE()) " +
            "AND YEAR(so.created_at) = YEAR(CURDATE())", nativeQuery = true)
    java.math.BigDecimal calculateTotalTransactionThisMonth();
}
