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
            "SUM(poi.expectedQty), " +
            "SUM(poi.acceptedQty), " +
            "SUM(poi.defectiveQty) " +
            "FROM PurchaseOrderItem poi " +
            "WHERE poi.purchaseOrder.supplier.id IN :supplierIds " +
            "AND poi.sku.id = :skuId "+
            "AND poi.purchaseOrder.status = 'COMPLETED' " +
            "GROUP BY poi.purchaseOrder.supplier.id")
    List<Object[]> getSupplierAcceptanceStats(@Param("supplierIds") List<Integer> supplierIds, @Param("skuId") Integer skuId);

    @Query("SELECT poi.sku.id, poi.price FROM PurchaseOrderItem poi " +
           "WHERE poi.sku.id IN :skuIds AND poi.purchaseOrder.status = 'COMPLETED' " +
           "AND poi.purchaseOrder.id = (" +
           "  SELECT MAX(poi2.purchaseOrder.id) FROM PurchaseOrderItem poi2 " +
           "  WHERE poi2.sku.id = poi.sku.id AND poi2.purchaseOrder.status = 'COMPLETED'" +
           ")")
    List<Object[]> findLatestImportPricesBySkuIds(@Param("skuIds") List<Integer> skuIds);
}
