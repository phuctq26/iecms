package com.iecms.repository;

import com.iecms.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Integer> {

        @EntityGraph(attributePaths = { "category", "brand", "season" })
        @Query("SELECT p FROM Product p WHERE " +
                        "(:keyword IS NULL OR LOWER(p.code) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR EXISTS (SELECT s FROM Sku s WHERE s.product = p AND LOWER(s.code) LIKE LOWER(CONCAT('%', :keyword, '%')))) " +
                        "AND (:isActive IS NULL OR p.isActive = :isActive) " +
                        "AND (:isSeasonEmpty = true OR p.season.id IN :seasonIds) " +
                        "AND (:brandId IS NULL OR p.brand.id = :brandId) " +
                        "AND (:categoryId IS NULL OR p.category.id = :categoryId) " +
                        "AND (:startDate IS NULL OR p.createdAt >= :startDate) " +
                        "AND (:endDate IS NULL OR p.createdAt <= :endDate) " +
                        "AND (:minSkuCount IS NULL OR (SELECT COUNT(s) FROM Sku s WHERE s.product = p) >= :minSkuCount) " +
                        "AND (:maxSkuCount IS NULL OR (SELECT COUNT(s) FROM Sku s WHERE s.product = p) <= :maxSkuCount) " +
                        "AND (:hasImage IS NULL OR (:hasImage = true AND p.imageUrl IS NOT NULL AND p.imageUrl <> '') OR (:hasImage = false AND (p.imageUrl IS NULL OR p.imageUrl = '')))")
        Page<Product> searchAndFilterProducts(
                        @Param("keyword") String keyword,
                        @Param("isActive") Boolean isActive,
                        @Param("seasonIds") List<Integer> seasonIds,
                        @Param("isSeasonEmpty") boolean isSeasonEmpty,
                        @Param("brandId") Integer brandId,
                        @Param("categoryId") Integer categoryId,
                        @Param("startDate") java.time.LocalDateTime startDate,
                        @Param("endDate") java.time.LocalDateTime endDate,
                        @Param("minSkuCount") Integer minSkuCount,
                        @Param("maxSkuCount") Integer maxSkuCount,
                        @Param("hasImage") Boolean hasImage,
                        Pageable pageable);

        // Ghi đè phương thức findById mặc định của JPA để tự động nạp Eager thực thể
        // liên kết
        @Override
        @EntityGraph(attributePaths = { "category", "brand", "season" })
        java.util.Optional<Product> findById(Integer id);

        boolean existsByCode(String code);

        boolean existsByNameIgnoreCase(String name);

        @Query("SELECT p.code FROM Product p WHERE p.code LIKE 'PROD%'")
        java.util.List<String> findProductCodesWithPrefix();

        @Query("SELECT p FROM Product p " +
                        "LEFT JOIN FETCH p.category " +
                        "LEFT JOIN FETCH p.brand " +
                        "LEFT JOIN FETCH p.season " +
                        "WHERE p.isActive = true")
        List<Product> findAllActiveProducts();

        boolean existsByNameIgnoreCaseAndBrandIdAndSeasonId(String name, Integer brandId,
                        Integer seasonId);

        boolean existsByNameIgnoreCaseAndBrandIdAndSeasonIdAndIdNot(String name, Integer brandId,
                        Integer seasonId, Integer id);

        long countByIsActiveTrue();

        long countByIsActiveFalse();

        @Query("SELECT COUNT(p) FROM Product p WHERE (SELECT COUNT(s) FROM Sku s WHERE s.product = p) = 0")
        long countProductsWithNoSku();

}