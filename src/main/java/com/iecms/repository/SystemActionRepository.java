package com.iecms.repository;

import com.iecms.entity.SystemAction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SystemActionRepository extends JpaRepository<SystemAction, Integer> {
    Optional<SystemAction> findByName(String name);
}
