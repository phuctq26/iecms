package com.iecms.repository;

import com.iecms.entity.SalesOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface SORepository extends JpaRepository<SalesOrder, Integer> {
    // Hàm đếm số lượng SO theo trạng thái
    long countByStatus(SalesOrder.SoStatus status);

    Optional<SalesOrder> findByCode(String code);

    @Query("SELECT so FROM SalesOrder so " +
           "JOIN FETCH so.partner " +
           "LEFT JOIN FETCH so.createdBy " +
           "LEFT JOIN FETCH so.pickedBy " +
           "WHERE so.code = :code")
    Optional<SalesOrder> findByCodeWithPartnerAndCreatorAndPicker(@Param("code") String code);
}