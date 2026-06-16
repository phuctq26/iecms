package com.iecms.repository;

import com.iecms.entity.Size;
import com.iecms.entity.SizeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SizeRepository extends JpaRepository<Size, Integer> {

    boolean existsByNameIgnoreCaseAndType(String name, SizeType type);
}
