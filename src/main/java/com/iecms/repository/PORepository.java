package com.iecms.repository;

import com.iecms.entity.PurchaseOrder;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PORepository extends JpaRepository<PurchaseOrder, Integer> {
    @Query("SELECT po FROM PurchaseOrder po " +
            "JOIN FETCH po.supplier " +
            "JOIN FETCH po.createdBy " +
            "ORDER BY po.createdAt DESC")
    List<PurchaseOrder> findAllWithSupplierAndUser();

}
