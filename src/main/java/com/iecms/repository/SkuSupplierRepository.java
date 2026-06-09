package com.iecms.repository;

import com.iecms.entity.SkuSupplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SkuSupplierRepository extends JpaRepository<SkuSupplier, Integer> {

    @Query("SELECT ss FROM SkuSupplier ss " +
            "JOIN FETCH ss.supplier sup " +
            "WHERE ss.sku.id = :skuId")
    List<SkuSupplier> findBySkuId(@Param("skuId") int skuId);

    @Query("SELECT ss.supplier, COUNT(DISTINCT ss.sku.id) FROM SkuSupplier ss " +
            "WHERE ss.sku.product.id = :productId " +
            "GROUP BY ss.supplier")
    List<Object[]> findSuppliersByProductId(@Param("productId") int productId);
}
