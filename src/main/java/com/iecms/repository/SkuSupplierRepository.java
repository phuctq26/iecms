package com.iecms.repository;

import com.iecms.entity.Sku;
import com.iecms.entity.SkuSupplier;
import com.iecms.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
public interface SkuSupplierRepository extends JpaRepository<SkuSupplier, Integer> {

    @Query("SELECT ss FROM SkuSupplier ss " +
            "JOIN FETCH ss.supplier sup " +
            "WHERE ss.sku.id = :skuId")
    List<SkuSupplier> findBySkuId(@Param("skuId") int skuId);

    @Modifying
    @Transactional
    @Query(value = "INSERT IGNORE INTO sku_suppliers (sku_id, supplier_id) VALUES (:skuId, :supplierId)", nativeQuery = true)
    int saveIfNotExist(@Param("skuId") int skuId, @Param("supplierId") int supplierId);
}
