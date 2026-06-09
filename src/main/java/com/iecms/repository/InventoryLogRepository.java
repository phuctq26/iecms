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

}
