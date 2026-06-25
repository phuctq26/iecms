package com.iecms.repository;

import com.iecms.entity.StorageZone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StorageZoneRepository extends JpaRepository<StorageZone, Integer> {
    Optional<StorageZone> findByName(String name);
    java.util.List<StorageZone> findAllByNameIn(java.util.Collection<String> names);

    @org.springframework.data.jpa.repository.Query("SELECT sz.name, COALESCE(SUM(s.stockQuantity), 0) " +
            "FROM StorageZone sz LEFT JOIN Sku s ON s.storageZone.id = sz.id " +
            "GROUP BY sz.id, sz.name")
    java.util.List<Object[]> getZoneStockQuantities();
}
