package com.iecms.repository;

import com.iecms.dto.SkuListDTO;
import com.iecms.entity.Sku;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.*;

@Repository
public interface SkuRepository extends JpaRepository<Sku, Integer> {

        @EntityGraph(attributePaths = {
                        "product",
                        "product.category",
                        "product.brand",
                        "product.season",
                        "size",
                        "color",
                        "locations"
        })
        @Query("SELECT s FROM Sku s " +
                        "LEFT JOIN s.product p " +
                        "LEFT JOIN p.brand b " +
                        "LEFT JOIN p.season se " +
                        "LEFT JOIN p.category c " +
                        "LEFT JOIN s.locations loc " +
                        "WHERE (:keyword IS NULL OR :keyword = '' " +
                        "  OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
                        "  OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                        "AND (:zoneId IS NULL OR (loc.id = :zoneId OR loc.parent.id = :zoneId OR loc.parent.parent.id = :zoneId OR loc.parent.parent.parent.id = :zoneId OR loc.parent.parent.parent.parent.id = :zoneId)) " +
                        "AND (:active IS NULL OR s.isActive = :active) " +
                        "AND (:stockStatus IS NULL OR :stockStatus = '' " +
                        "  OR (:stockStatus = 'SAFE' AND s.stockQuantity >= s.minimumThreshold) " +
                        "  OR (:stockStatus = 'LOW'  AND s.stockQuantity <  s.minimumThreshold)) " +
                        "AND (:brandId IS NULL OR b.id = :brandId) " +
                        "AND (:seasonId IS NULL OR se.id = :seasonId) " +
                        "AND (:categoryId IS NULL OR c.id = :categoryId)")
        Page<Sku> findSkusFiltered(@Param("keyword") String keyword,
                        @Param("zoneId") Integer zoneId,
                        @Param("stockStatus") String stockStatus,
                        @Param("active") Boolean active,
                        @Param("brandId") Integer brandId,
                        @Param("seasonId") Integer seasonId,
                        @Param("categoryId") Integer categoryId,
                        Pageable pageable);

        @Query("SELECT distinct s.id FROM Sku s " +
                        "LEFT JOIN s.product p " +
                        "LEFT JOIN p.brand b " +
                        "LEFT JOIN p.season se " +
                        "LEFT JOIN p.category c " +
                        "LEFT JOIN s.locations loc " +
                        "WHERE (:keyword IS NULL OR :keyword = '' " +
                        "  OR LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
                        "  OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
                        "AND (:zoneId IS NULL OR (loc.id = :zoneId OR loc.parent.id = :zoneId OR loc.parent.parent.id = :zoneId OR loc.parent.parent.parent.id = :zoneId OR loc.parent.parent.parent.parent.id = :zoneId)) " +
                        "AND (:active IS NULL OR s.isActive = :active) " +
                        "AND (:stockStatus IS NULL OR :stockStatus = '' " +
                        "  OR (:stockStatus = 'SAFE' AND s.stockQuantity >= s.minimumThreshold) " +
                        "  OR (:stockStatus = 'LOW'  AND s.stockQuantity <  s.minimumThreshold)) " +
                        "AND (:brandId IS NULL OR b.id = :brandId) " +
                        "AND (:seasonId IS NULL OR se.id = :seasonId) " +
                        "AND (:categoryId IS NULL OR c.id = :categoryId)")
        List<Integer> findSkusIdFiltered(@Param("keyword") String keyword,
                        @Param("zoneId") Integer zoneId,
                        @Param("stockStatus") String stockStatus,
                        @Param("active") Boolean active,
                        @Param("brandId") Integer brandId,
                        @Param("seasonId") Integer seasonId,
                        @Param("categoryId") Integer categoryId);

        @Query("""
                                select count(distinct s.color.id) from Sku s
                                where s.id in :skuList
                        """)
        long findNumberOfColor(@Param("skuList") List<Integer> skuList);

        @Query("""
                                select count(distinct s.size.id) from Sku s
                                where s.id in :skuList
                        """)
        long findNumberOfSize(@Param("skuList") List<Integer> skuList);

        @Query("SELECT s FROM Sku s " +
                        "JOIN FETCH s.product p " +
                        "LEFT JOIN FETCH p.category " +
                        "LEFT JOIN FETCH p.brand " +
                        "LEFT JOIN FETCH p.season " +
                        "JOIN FETCH s.size sz " +
                        "JOIN FETCH s.color c " +
                        "LEFT JOIN FETCH s.locations " +
                        "WHERE s.id = :id")
        Optional<Sku> findByIdWithRelations(@Param("id") int id);

        @Query("SELECT s FROM Sku s " +
                        "JOIN FETCH s.product p " +
                        "LEFT JOIN FETCH p.category " +
                        "LEFT JOIN FETCH p.brand " +
                        "LEFT JOIN FETCH p.season " +
                        "JOIN FETCH s.size sz " +
                        "JOIN FETCH s.color c")
        List<Sku> findAllWithRelations();

        boolean existsByCode(String code);

        @Query("SELECT s FROM Sku s " +
                        "JOIN FETCH s.product p " +
                        "LEFT JOIN FETCH p.brand " +
                        "LEFT JOIN FETCH p.season " +
                        "JOIN FETCH s.color c " +
                        "JOIN FETCH s.size sz " +
                        "LEFT JOIN FETCH s.locations " +
                        "WHERE p.id = :productId AND s.isActive = true " +
                        "ORDER BY s.code ASC, s.id ASC")
        List<Sku> findByProductId(@Param("productId") int productId);

        @Query("SELECT s FROM Sku s " +
                        "JOIN FETCH s.product p " +
                        "LEFT JOIN FETCH p.brand " +
                        "LEFT JOIN FETCH p.season " +
                        "JOIN FETCH s.color c " +
                        "JOIN FETCH s.size sz " +
                        "LEFT JOIN FETCH s.locations " +
                        "WHERE p.id = :productId AND s.isActive = true " +
                        "ORDER BY s.code ASC, s.id ASC")
        List<Sku> findActiveByProductId(@Param("productId") int productId);

        @Query("SELECT COUNT(s) FROM Sku s WHERE s.product.id = :productId")
        int countByProductId(@Param("productId") int productId);

        // Đếm số SKU đang hoạt động
        long countByIsActiveTrue();

        List<Sku> findByIsActiveTrue();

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

        @Query("SELECT ss.sku FROM SkuSupplier ss " +
                        "LEFT JOIN FETCH ss.sku.product " +
                        "LEFT JOIN FETCH ss.sku.size " +
                        "LEFT JOIN FETCH ss.sku.color " +
                        "WHERE ss.supplier.id = :supplierId AND ss.sku.isActive = true")
        List<Sku> findAllActiveSkuBySupplierId(@Param("supplierId") int supplierId);

        java.util.List<Sku> findByCodeIn(java.util.Collection<String> codes);

        Optional<Sku> findByCode(String code);

        /**
         * Lấy các SKU active thuộc một Location cụ thể (bất kỳ cấp nào).
         * Dùng cho phiếu kiểm kê theo khu vực.
         */
        @Query("SELECT DISTINCT s FROM Sku s " +
                        "JOIN FETCH s.product p " +
                        "LEFT JOIN FETCH p.category " +
                        "JOIN FETCH s.size sz " +
                        "JOIN FETCH s.color c " +
                        "LEFT JOIN FETCH s.locations loc " +
                        "WHERE loc.id = :locationId AND s.isActive = true")
        List<Sku> findActiveByLocationId(@Param("locationId") int locationId);

        /**
         * Lấy các SKU active thuộc một Location cụ thể hoặc bất kỳ Location con nào của
         * nó.
         * Dùng khi muốn lấy toàn bộ SKU thuộc một khu vực (bao gồm cả cấp con).
         */
        @Query("SELECT DISTINCT s FROM Sku s " +
                        "JOIN FETCH s.product p " +
                        "LEFT JOIN FETCH p.category " +
                        "JOIN FETCH s.size sz " +
                        "JOIN FETCH s.color c " +
                        "JOIN s.locations loc " +
                        "WHERE (loc.id IN :locationIds " +
                        "   OR loc.parent.id IN :locationIds " +
                        "   OR loc.parent.parent.id IN :locationIds " +
                        "   OR loc.parent.parent.parent.id IN :locationIds " +
                        "   OR loc.parent.parent.parent.parent.id IN :locationIds " +
                        "   OR loc.parent.parent.parent.parent.parent.id IN :locationIds)")
        List<Sku> findActiveByLocationIds(@Param("locationIds") List<Integer> locationIds);

        /**
         * Tính tổng tồn kho của tất cả SKU thuộc về một sản phẩm (Product).
         */
        @Query("SELECT COALESCE(SUM(s.stockQuantity), 0) FROM Sku s WHERE s.product.id = :productId")
        long sumStockQuantityByProductId(@Param("productId") int productId);
}
