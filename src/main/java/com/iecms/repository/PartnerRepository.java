package com.iecms.repository;

import com.iecms.entity.Partner;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PartnerRepository extends JpaRepository<Partner, Integer> {

    @Query("SELECT p FROM Partner p WHERE " +
            "(:query IS NULL OR :query = '' OR p.code LIKE %:query% OR p.name LIKE %:query% OR p.contactName LIKE %:query% OR p.phone LIKE %:query%) " +
            "AND (:type IS NULL OR p.type = :type) " +
            "AND (:isActive IS NULL OR p.isActive = :isActive) " +
            "ORDER BY p.id DESC")
    List<Partner> searchPartners(@Param("query") String query,
                                 @Param("type") Partner.PartnerType type,
                                 @Param("isActive") Boolean isActive);
}