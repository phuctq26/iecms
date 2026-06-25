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

        @EntityGraph(attributePaths = { "category", "brand", "season", "collection" })
        @Query("SELECT p FROM Product p WHERE " +
                        "(:keyword IS NULL OR LOWER(p.code) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) "
                        +
                        "AND (:isActive IS NULL OR p.isActive = :isActive)")
        Page<Product> searchAndFilterProducts(@Param("keyword") String keyword,
                        @Param("isActive") Boolean isActive,
                        Pageable pageable);

        // Ghi đè phương thức findById mặc định của JPA để tự động nạp Eager thực thể
        // liên kết
        @Override
        @EntityGraph(attributePaths = { "category", "brand", "season", "collection" })
        java.util.Optional<Product> findById(Integer id);

        boolean existsByCode(String code);

        boolean existsByNameIgnoreCase(String name);

        @Query("SELECT p.code FROM Product p WHERE p.code LIKE 'PROD%'")
        java.util.List<String> findProductCodesWithPrefix();

        @Query("SELECT p FROM Product p " +
                        "LEFT JOIN FETCH p.category " +
                        "LEFT JOIN FETCH p.brand " +
                        "LEFT JOIN FETCH p.season " +
                        "LEFT JOIN FETCH p.collection " +
                        "WHERE p.isActive = true")
        List<Product> findAllActiveProducts();

        boolean existsByNameIgnoreCaseAndBrandIdAndSeasonIdAndCollectionId(String name, Integer brandId,
                        Integer seasonId, Integer collectionId);

        boolean existsByNameIgnoreCaseAndBrandIdAndSeasonIdAndCollectionIdAndIdNot(String name, Integer brandId,
                        Integer seasonId, Integer collectionId, Integer id);

}