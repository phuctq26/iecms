package com.iecms.repository;

import com.iecms.entity.Season;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SeasonRepository extends JpaRepository<Season, Integer> {
    List<Season> findAllByOrderByIdDesc();
    List<Season> findAllByOrderByNameAsc();
}
