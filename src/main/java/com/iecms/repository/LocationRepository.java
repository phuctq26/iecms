package com.iecms.repository;

import com.iecms.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LocationRepository extends JpaRepository<Location, Integer> {

    /** Lấy tất cả Location theo cấp (WAREHOUSE, ZONE, AISLE, SHELF, LEVEL, BIN) */
    List<Location> findByLevelTypeOrderByNameAsc(Location.LevelType levelType);

    /** Lấy các Location con trực tiếp của một Location cha */
    List<Location> findByParentIdOrderByNameAsc(int parentId);

    /** Kiểm tra xem Location có con trực tiếp hay không */
    boolean existsByParentId(int parentId);

    /** Lấy tất cả Location con trực tiếp của parent (nullable — lấy root nếu null) */
    @Query("SELECT l FROM Location l WHERE l.parent IS NULL ORDER BY l.name ASC")
    List<Location> findRootLocations();

    /** Tìm Location theo code */
    Optional<Location> findByCode(String code);

    /** Tìm Location theo name */
    Optional<Location> findByName(String name);

    /** Tìm các Location theo danh sách tên */
    List<Location> findAllByNameIn(java.util.Collection<String> names);

    /** Tìm các Location theo levelType và parentId */
    List<Location> findByLevelTypeAndParentIdOrderByNameAsc(Location.LevelType levelType, int parentId);

    /**
     * Tổng hợp tồn kho theo Location cấp ZONE (dùng cho Dashboard).
     * Tính tổng stockQuantity của tất cả SKU có ít nhất 1 location thuộc ZONE này.
     */
    @Query(value = """
        WITH RECURSIVE loc_tree AS (
            SELECT id AS root_zone_id, id AS current_id
            FROM locations 
            WHERE level_type = 'ZONE'
            
            UNION ALL
            
            SELECT lt.root_zone_id, l.id AS current_id
            FROM locations l
            INNER JOIN loc_tree lt ON l.parent_id = lt.current_id
        )
        SELECT z.name, COALESCE(SUM(s.stock_quantity), 0)
        FROM locations z
        LEFT JOIN (
            SELECT DISTINCT lt.root_zone_id, sl.sku_id
            FROM loc_tree lt
            JOIN sku_locations sl ON sl.location_id = lt.current_id
        ) unique_skus ON unique_skus.root_zone_id = z.id
        LEFT JOIN skus s ON s.id = unique_skus.sku_id
        WHERE z.level_type = 'ZONE'
        GROUP BY z.id, z.name
        """, nativeQuery = true)
    List<Object[]> getZoneStockQuantities();

    /**
     * Lấy tất cả Location con (đệ quy) của một Location cha theo ID.
     * Dùng native query để đệ quy với MySQL CTE.
     */
    @Query(value = """
        WITH RECURSIVE loc_tree AS (
            SELECT id FROM locations WHERE id = :parentId
            UNION ALL
            SELECT l.id FROM locations l
            INNER JOIN loc_tree lt ON l.parent_id = lt.id
        )
        SELECT * FROM locations WHERE id IN (SELECT id FROM loc_tree)
        """, nativeQuery = true)
    List<Location> findAllDescendants(@Param("parentId") int parentId);

}
