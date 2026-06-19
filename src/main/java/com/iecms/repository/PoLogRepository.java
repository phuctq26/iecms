package com.iecms.repository;

import com.iecms.entity.PoLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface PoLogRepository extends JpaRepository<PoLog, Integer> {
}
