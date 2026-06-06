package com.iecms.repository;

import com.iecms.entity.SystemLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface SystemLogRepository extends JpaRepository<SystemLog, Integer> {

    @Query(value = "SELECT l FROM SystemLog l LEFT JOIN FETCH l.performedBy LEFT JOIN FETCH l.action WHERE " +
            "(:startDate IS NULL OR l.createdAt >= :startDate) AND " +
            "(:endDate IS NULL OR l.createdAt <= :endDate) AND " +
            "(:actionTypes IS NULL OR l.action.name IN :actionTypes) AND " + // Sử dụng IN tại đây
            "(:performedBy IS NULL OR :performedBy = '' OR UPPER(l.performedBy.email) LIKE UPPER(CONCAT('%', :performedBy, '%')))",
            countQuery = "SELECT COUNT(l) FROM SystemLog l WHERE " +
                    "(:startDate IS NULL OR l.createdAt >= :startDate) AND " +
                    "(:endDate IS NULL OR l.createdAt <= :endDate) AND " +
                    "(:actionTypes IS NULL OR l.action.name IN :actionTypes) AND " +
                    "(:performedBy IS NULL OR :performedBy = '' OR UPPER(l.performedBy.email) LIKE UPPER(CONCAT('%', :performedBy, '%')))")
    Page<SystemLog> filterSystemLogs(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("actionTypes") List<String> actionTypes, // Nhớ đổi sang List<String> ở đây
            @Param("performedBy") String performedBy,
            Pageable pageable
    );
}