package com.iecms.repository;

import com.iecms.entity.Partner;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PartnerRepository extends JpaRepository<Partner, Integer> {

        @Query("SELECT p FROM Partner p WHERE " +
                        "(:query IS NULL OR :query = '' OR p.code LIKE %:query% OR p.name LIKE %:query% OR p.contactName LIKE %:query% OR p.phone LIKE %:query%) "
                        +
                        "AND (:type IS NULL OR p.type = :type) " +
                        "AND (:isActive IS NULL OR p.isActive = :isActive)")
        Page<Partner> searchPartners(@Param("query") String query,
                        @Param("type") Partner.PartnerType type,
                        @Param("isActive") Boolean isActive,
                        Pageable pageable);

        // Dùng cho form Thêm mới (Kiểm tra xem sđt/địa chỉ đã có ai dùng chưa)
        boolean existsByPhone(String phone);

        boolean existsByAddress(String address);

        // Dùng cho form Chỉnh sửa (Kiểm tra xem sđt/địa chỉ đã có ai dùng chưa)
        boolean existsByPhoneAndIdNot(String phone, int id);

        boolean existsByAddressAndIdNot(String address, int id);
}