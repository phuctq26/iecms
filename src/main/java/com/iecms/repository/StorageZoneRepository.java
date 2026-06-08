package com.iecms.repository;

import com.iecms.entity.StorageZone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface StorageZoneRepository extends JpaRepository<StorageZone, Integer> {
}
