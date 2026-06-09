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
            "AND poi.purchaseOrder.status = 'COMPLETED' " +
            "GROUP BY poi.purchaseOrder.supplier.id")
    List<Object[]> getSupplierAcceptanceStats(@Param("supplierIds") List<Integer> supplierIds);
}
