package com.iecms.repository;

import com.iecms.entity.SystemLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;

@Repository
public interface SystemLogRepository extends JpaRepository<SystemLog, Integer> {
    @Query(value = "SELECT l FROM SystemLog l LEFT JOIN FETCH l.performedBy WHERE " +
            "(:startDate IS NULL OR l.createdAt >= :startDate) AND " +
            "(:endDate IS NULL OR l.createdAt <= :endDate) AND " +
            "(:actionType IS NULL OR :actionType = '' OR UPPER(l.actionType) LIKE UPPER(CONCAT('%', :actionType, '%'))) AND " +
            "(:performedBy IS NULL OR :performedBy = '' OR UPPER(l.performedBy.email) LIKE UPPER(CONCAT('%', :performedBy, '%')))",
            countQuery = "SELECT COUNT(l) FROM SystemLog l WHERE " +
            "(:startDate IS NULL OR l.createdAt >= :startDate) AND " +
            "(:endDate IS NULL OR l.createdAt <= :endDate) AND " +
            "(:actionType IS NULL OR :actionType = '' OR UPPER(l.actionType) LIKE UPPER(CONCAT('%', :actionType, '%'))) AND " +
            "(:performedBy IS NULL OR :performedBy = '' OR UPPER(l.performedBy.email) LIKE UPPER(CONCAT('%', :performedBy, '%')))")
    Page<SystemLog> filterSystemLogs(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("actionType") String actionType,
            @Param("performedBy") String performedBy,
            Pageable pageable
    );
}