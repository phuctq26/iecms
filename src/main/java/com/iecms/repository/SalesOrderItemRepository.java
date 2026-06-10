package com.iecms.repository;

import com.iecms.entity.SalesOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SalesOrderItemRepository extends JpaRepository<SalesOrderItem, Integer> {
    @Query("SELECT COALESCE(SUM(soi.orderedQty), 0) " +
            "FROM SalesOrderItem soi " +
            "WHERE soi.salesOrder.status IN ('APPROVED', 'PICKING', 'PICKED') " +
            "AND soi.sku.id = :skuId")
    int findCommittedQtyBySkuId(@Param("skuId") int skuId);
}
