package com.iecms.repository;

import com.iecms.entity.InventoryCheck;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface InventoryCheckRepository extends JpaRepository<InventoryCheck, Integer> {
    java.util.List<InventoryCheck> findByReferenceSoCode(String soCode);
}
