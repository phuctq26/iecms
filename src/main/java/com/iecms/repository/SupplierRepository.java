package com.iecms.repository;

import com.iecms.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import java.util.List;

public interface SupplierRepository extends JpaRepository<Supplier, Integer> {


    @Query("SELECT s FROM Supplier s WHERE " +
            "(:query IS NULL OR :query = '' OR LOWER(s.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(s.code) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(s.contactName) LIKE LOWER(CONCAT('%', :query, '%'))) AND " +
            "(:status IS NULL OR :status = '' OR " +
            "(:status = 'ACTIVE' AND s.isActive = true) OR " +
            "(:status = 'INACTIVE' AND s.isActive = false))")
    Page<Supplier> searchSuppliers(@Param("query") String query, @Param("status") String status, Pageable pageable);

    Supplier findByCode(String code);
    Supplier findByEmail(String email);
    Supplier findByPhone(String phone);
    Supplier findByAddress(String address);
    Supplier findByName(String name);
    List<Supplier> findAllByIsActiveTrue();
}