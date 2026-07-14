package com.iecms.repository;

import com.iecms.entity.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Integer> {

    @Query("SELECT ii FROM InventoryItem ii " +
            "JOIN FETCH ii.sku s " +
            "LEFT JOIN FETCH s.product " +
            "LEFT JOIN FETCH s.color " +
            "LEFT JOIN FETCH s.size " +
            "LEFT JOIN FETCH ii.storageZone " +
            "WHERE ii.inventoryCheck.id = :checkId")
    List<InventoryItem> findByInventoryCheckIdWithDetails(@Param("checkId") int checkId);
}
