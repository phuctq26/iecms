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
            "LEFT JOIN FETCH s.locations " +
            "LEFT JOIN FETCH s.product " +
            "LEFT JOIN FETCH s.color " +
            "LEFT JOIN FETCH s.size " +
            "LEFT JOIN FETCH ii.location " +
            "WHERE ii.inventoryCheck.id = :checkId")
    List<InventoryItem> findByInventoryCheckIdWithDetails(@Param("checkId") int checkId);

    /** Đếm số lượng item trong phiếu kiểm kê */
    int countByInventoryCheckId(int checkId);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM InventoryItem ii WHERE ii.inventoryCheck.id = :checkId")
    void deleteByInventoryCheckId(@Param("checkId") int checkId);
}
