package com.iecms.repository;

import com.iecms.entity.InventoryCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface InventoryCheckRepository extends JpaRepository<InventoryCheck, Integer> {
    Optional<InventoryCheck> findByCode(String code);

    @Query("SELECT ic FROM InventoryCheck ic " +
           "JOIN FETCH ic.assignedStaff " +
           "WHERE ic.code = :code")
    Optional<InventoryCheck> findByCodeWithStaff(@Param("code") String code);
}
