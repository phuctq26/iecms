package com.iecms.repository;

import com.iecms.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * @deprecated Đã được thay thế bởi {@link LocationRepository}.
 * Repository này được giữ lại tạm thời để đảm bảo không lỗi import,
 * nhưng sẽ bị xóa sau khi tất cả controller/service được cập nhật.
 *
 * StorageZone entity đã được thay thế bởi Location entity với cấu trúc phân tầng:
 * WAREHOUSE → ZONE → AISLE → SHELF → LEVEL → BIN
 */
@Deprecated
@Repository
public interface StorageZoneRepository extends JpaRepository<Location, Integer> {

    Optional<Location> findByName(String name);

    List<Location> findAllByNameIn(java.util.Collection<String> names);

    @Query("SELECT l.name, COALESCE(SUM(s.stockQuantity), 0) " +
           "FROM Location l LEFT JOIN l.skus s " +
           "WHERE l.levelType = com.iecms.entity.Location$LevelType.ZONE " +
           "GROUP BY l.id, l.name")
    List<Object[]> getZoneStockQuantities();
}
