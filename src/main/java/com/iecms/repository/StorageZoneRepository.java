package com.iecms.repository;

import com.iecms.entity.StorageZone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StorageZoneRepository extends JpaRepository<StorageZone, Integer> {
    Optional<StorageZone> findByName(String name);
    java.util.List<StorageZone> findAllByNameIn(java.util.Collection<String> names);

}
