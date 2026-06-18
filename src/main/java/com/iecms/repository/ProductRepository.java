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

    @EntityGraph(attributePaths = { "category" })
    @Query("SELECT p FROM Product p WHERE " +
            "(:keyword IS NULL OR LOWER(p.code) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) "
            +
            "AND (:isActive IS NULL OR p.isActive = :isActive)")
    Page<Product> searchAndFilterProducts(@Param("keyword") String keyword,
            @Param("isActive") Boolean isActive,
            Pageable pageable);

    // Ghi đè phương thức findById mặc định của JPA để tự động nạp Eager thực thể
    // Category liên kết
    @Override
    @EntityGraph(attributePaths = { "category" })
    java.util.Optional<Product> findById(Integer id);

    boolean existsByCode(String code);

    boolean existsByNameIgnoreCase(String name);

    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Product p WHERE TRIM(p.name) = TRIM(:name)")
    boolean existsByNameIgnoreCaseAndTrimmed(@Param("name") String name);

    @Query("SELECT CASE WHEN COUNT(p) > 0 THEN true ELSE false END FROM Product p WHERE TRIM(p.name) = TRIM(:name) AND p.id != :id")
    boolean existsByNameIgnoreCaseAndTrimmedAndIdNot(@Param("name") String name, @Param("id") Integer id);

    @Query("SELECT p.code FROM Product p WHERE p.code LIKE 'PROD%'")
    java.util.List<String> findProductCodesWithPrefix();

    @Query("SELECT p FROM Product p JOIN FETCH p.category WHERE p.isActive = true")
    List<Product> findAllActiveProducts();
}