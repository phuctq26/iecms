package com.iecms.repository;

import com.iecms.entity.PurchaseOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItem, Integer> {






    @Query("SELECT poi.purchaseOrder.supplier.id, " +
            "COUNT(DISTINCT poi.purchaseOrder.id) " +
            "FROM PurchaseOrderItem poi " +
            "WHERE poi.sku.id = :skuId " +
            "AND poi.purchaseOrder.supplier.id IN :supplierIds " +
            "AND poi.purchaseOrder.status = 'COMPLETED' " +
            "AND (:startDate IS NULL OR poi.purchaseOrder.createdAt >= :startDate) " +
            "AND (:endDate IS NULL OR poi.purchaseOrder.createdAt <= :endDate) " +
            "GROUP BY poi.purchaseOrder.supplier.id")
    List<Object[]> getSupplierImportedPOCountWithTimeFilter(
            @Param("supplierIds") List<Integer> supplierIds,
            @Param("skuId") Integer skuId,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate
    );

    @Query("SELECT poi.purchaseOrder.supplier.id, poi.price " +
           "FROM PurchaseOrderItem poi " +
           "WHERE poi.sku.id = :skuId " +
           "AND poi.purchaseOrder.supplier.id IN :supplierIds " +
           "AND poi.purchaseOrder.status = 'COMPLETED' " +
           "AND (:startDate IS NULL OR poi.purchaseOrder.createdAt >= :startDate) " +
           "AND (:endDate IS NULL OR poi.purchaseOrder.createdAt <= :endDate) " +
           "AND poi.purchaseOrder.id = (" +
           "  SELECT MAX(poi2.purchaseOrder.id) FROM PurchaseOrderItem poi2 " +
           "  WHERE poi2.sku.id = :skuId " +
           "  AND poi2.purchaseOrder.supplier.id = poi.purchaseOrder.supplier.id " +
           "  AND poi2.purchaseOrder.status = 'COMPLETED' " +
           "  AND (:startDate IS NULL OR poi2.purchaseOrder.createdAt >= :startDate) " +
           "  AND (:endDate IS NULL OR poi2.purchaseOrder.createdAt <= :endDate)" +
           ")")
    List<Object[]> findLatestImportPriceWithTimeFilter(
            @Param("supplierIds") List<Integer> supplierIds,
            @Param("skuId") Integer skuId,
            @Param("startDate") java.time.LocalDateTime startDate,
            @Param("endDate") java.time.LocalDateTime endDate
    );
}

