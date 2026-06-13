package com.iecms.repository;

import com.iecms.entity.SizeType;
import com.iecms.entity.Sku;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public interface SkuRepository extends JpaRepository<Sku, Integer> {

        @Query(value = "SELECT s FROM Sku s " +
                        "JOIN FETCH s.product p " +
                        "JOIN FETCH s.size sz " +
                        "JOIN FETCH s.color c " +
                        "LEFT JOIN FETCH s.storageZone z " +
                        "WHERE (:keyword IS NULL OR :keyword = '' " +
                        "  OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
                        "  OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                        "AND (:zoneId IS NULL OR z.id = :zoneId) " +
                        "AND (:active IS NULL OR s.isActive = :active) " +
                        "AND (:stockStatus IS NULL OR :stockStatus = '' " +
                        "  OR (:stockStatus = 'SAFE' AND s.stockQuantity >= s.minimumThreshold) " +
                        "  OR (:stockStatus = 'LOW'  AND s.stockQuantity <  s.minimumThreshold))", countQuery = "SELECT COUNT(s) FROM Sku s "
                                        +
                                        "JOIN s.product p " +
                                        "LEFT JOIN s.storageZone z " +
                                        "WHERE (:keyword IS NULL OR :keyword = '' " +
                                        "  OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
                                        "  OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                                        "AND (:zoneId IS NULL OR z.id = :zoneId) " +
                                        "AND (:active IS NULL OR s.isActive = :active) " +
                                        "AND (:stockStatus IS NULL OR :stockStatus = '' " +
                                        "  OR (:stockStatus = 'SAFE' AND s.stockQuantity >= s.minimumThreshold) " +
                                        "  OR (:stockStatus = 'LOW'  AND s.stockQuantity <  s.minimumThreshold))")
        Page<Sku> findSkusFiltered(@Param("keyword") String keyword,
                        @Param("zoneId") Integer zoneId,
                        @Param("stockStatus") String stockStatus,
                        @Param("active") Boolean active,
                        Pageable pageable);

        @Query("SELECT s FROM Sku s " +
                        "JOIN FETCH s.product p " +
                        "JOIN FETCH s.size sz " +
                        "JOIN FETCH s.color c " +
                        "LEFT JOIN FETCH s.storageZone z " +
                        "WHERE s.id = :id")
        Optional<Sku> findByIdWithRelations(@Param("id") int id);

        boolean existsByCode(String code);


        @Query("SELECT s FROM Sku s " +
                        "JOIN FETCH s.product p " +
                        "JOIN FETCH s.color c " +
                        "JOIN FETCH s.size sz " +
                        "LEFT JOIN FETCH s.storageZone z " +
                        "WHERE p.id = :productId")
        List<Sku> findByProductId(@Param("productId") int productId);

        @Query(value = "SELECT s FROM Sku s " +
                        "JOIN FETCH s.product p " +
                        "JOIN FETCH s.size sz " +
                        "JOIN FETCH s.color c " +
                        "LEFT JOIN FETCH s.storageZone z " +
                        "WHERE (:keyword IS NULL OR :keyword = '' " +
                        "  OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
                        "  OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                        "AND (:zoneId IS NULL OR z.id = :zoneId) " +
                        "AND (:active IS NULL OR s.isActive = :active) " +
                        "AND (:stockStatus IS NULL OR :stockStatus = '' " +
                        "  OR (:stockStatus = 'SAFE' AND s.stockQuantity >= s.minimumThreshold) " +
                        "  OR (:stockStatus = 'LOW'  AND s.stockQuantity <  s.minimumThreshold))")
        List<Sku> findSkusFilteredList(@Param("keyword") String keyword,
                        @Param("zoneId") Integer zoneId,
                        @Param("stockStatus") String stockStatus,
                        @Param("active") Boolean active);

        @Query("SELECT COUNT(s) FROM Sku s WHERE s.product.id = :productId")
        int countByProductId(@Param("productId") int productId);

        // Đếm số SKU đang hoạt động
        long countByIsActiveTrue();

        // Đếm số SKU có tồn kho dưới ngưỡng tối thiểu
        @Query("SELECT COUNT(s) FROM Sku s WHERE s.stockQuantity < s.minimumThreshold")
        long countLowStockSkus();

        // Lấy danh sách SKU có tồn kho dưới ngưỡng tối thiểu, sắp xếp từ thấp đến cao
        @Query("SELECT s FROM Sku s " +
                "JOIN FETCH s.product p " +
                "JOIN FETCH p.category cat " +
                "JOIN FETCH s.color c " +
                "JOIN FETCH s.size sz " +
                "WHERE s.stockQuantity < s.minimumThreshold " +
                "ORDER BY s.stockQuantity ASC")
        java.util.List<Sku> findLowStockSkus(org.springframework.data.domain.Pageable pageable);
}
