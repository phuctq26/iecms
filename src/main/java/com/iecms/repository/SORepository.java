package com.iecms.repository;

import com.iecms.entity.SalesOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SORepository extends JpaRepository<SalesOrder, Integer> {
    // Hàm đếm số lượng SO theo trạng thái
    long countByStatus(SalesOrder.SoStatus status);
}