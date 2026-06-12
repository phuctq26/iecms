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
}
