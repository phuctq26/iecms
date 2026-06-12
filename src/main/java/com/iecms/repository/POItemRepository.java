package com.iecms.repository;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.PurchaseOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface POItemRepository extends JpaRepository<PurchaseOrderItem, Integer> {
    @Query("SELECT poi FROM PurchaseOrderItem poi " +
            "JOIN FETCH poi.sku s " +
            "JOIN FETCH s.product " +
            "WHERE poi.purchaseOrder.code = :code")
    List<PurchaseOrderItem> getItemsByPoCode(@Param("code") String code);
}
