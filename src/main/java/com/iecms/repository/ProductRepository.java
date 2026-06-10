package com.iecms.repository;

import com.iecms.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Integer> {

    // BẠN CHỈ CẦN THÊM ĐÚNG 1 DÒNG NÀY VÀO LÀ XONG:
    @EntityGraph(attributePaths = {"category"})

    @Query("SELECT p FROM Product p WHERE " +
            "(:keyword IS NULL OR LOWER(p.code) LIKE LOWER(CONCAT('%', :keyword, '%')) OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
            "AND (:isActive IS NULL OR p.isActive = :isActive)")
    Page<Product> searchAndFilterProducts(@Param("keyword") String keyword,
                                          @Param("isActive") Boolean isActive,
                                          Pageable pageable);
}