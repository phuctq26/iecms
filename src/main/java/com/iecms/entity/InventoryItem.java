package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.List;
import java.util.ArrayList;

@Entity
@Table(name = "inventory_items")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@ToString(exclude = { "inventoryCheck", "sku" })
public class InventoryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_check_id", nullable = false)
    private InventoryCheck inventoryCheck;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sku_id", nullable = false)
    private Sku sku;

    @Column(name = "system_qty", nullable = false)
    private int systemQty;

    @Column(name = "actual_qty")
    private Integer actualQty;

    @Column(name = "defective_qty", nullable = false)
    private int defectiveQty; // Mặc định là 0

    @Column(name = "reason")
    private String reason; // Nguyên nhân chênh lệch tồn

    @Column(name = "is_adjusted", nullable = false)
    private boolean isAdjusted; // Đã xử lý điều chỉnh tồn kho vật lý và ghi log chưa

    /**
     * Vị trí Location (theo cấu trúc phân tầng WAREHOUSE→ZONE→AISLE→SHELF→LEVEL→BIN).
     * Snapshot khu vực kiểm kê lúc tạo phiếu kiểm kê.
     * Cột: zone_id (tên cũ giữ nguyên để không cần migration DB).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "location_id")
    private Location location; // Snapshot khu vực lúc kiểm kê

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category; // Snapshot danh mục lúc kiểm kê

    /**
     * Lấy đường dẫn vị trí chi tiết của SKU theo phân cấp (Kho > Khu vực > Dãy > Kệ > Tầng > Ngăn).
     * Phục vụ đắc lực cho người kiểm kho tìm vị trí của mặt hàng.
     */
    public String getLocationPath() {
        if (sku == null || sku.getLocations() == null || sku.getLocations().isEmpty()) {
            return "Chưa phân khu";
        }
        // Lấy location đầu tiên gắn với SKU
        Location loc = sku.getLocations().iterator().next();
        List<String> parts = new ArrayList<>();
        Location current = loc;
        while (current != null) {
            parts.add(0, current.getName());
            current = current.getParent();
        }
        return String.join(" > ", parts);
    }

    /**
     * Lấy đường dẫn cấp Dãy (Zone > Aisle) để gom nhóm Thẻ Dãy lớn
     */
    public String getAislePath() {
        if (sku == null || sku.getLocations() == null || sku.getLocations().isEmpty()) {
            return "Chưa phân khu vực";
        }
        Location loc = sku.getLocations().iterator().next();
        List<Location> chain = new ArrayList<>();
        Location current = loc;
        while (current != null) {
            if (current.getLevelType() != Location.LevelType.WAREHOUSE) {
                chain.add(0, current);
            }
            current = current.getParent();
        }
        if (chain.isEmpty()) return "Kho tổng";

        List<String> aisleParts = new ArrayList<>();
        for (Location l : chain) {
            aisleParts.add(l.getName());
            if (l.getLevelType() == Location.LevelType.AISLE) {
                break;
            }
        }
        return String.join(" > ", aisleParts);
    }

    /**
     * Lấy đường dẫn vị trí từ Kệ trở xuống (Kệ > Tầng > Ngăn) để gom nhóm thẻ con
     */
    public String getShelfBinPath() {
        if (sku == null || sku.getLocations() == null || sku.getLocations().isEmpty()) {
            return "Chưa phân vị trí chi tiết";
        }
        Location loc = sku.getLocations().iterator().next();
        List<Location> chain = new ArrayList<>();
        Location current = loc;
        while (current != null) {
            if (current.getLevelType() != Location.LevelType.WAREHOUSE) {
                chain.add(0, current);
            }
            current = current.getParent();
        }
        if (chain.isEmpty()) return "Toàn kho";

        boolean pastAisle = false;
        List<String> binParts = new ArrayList<>();
        for (Location l : chain) {
            if (pastAisle) {
                binParts.add(l.getName());
            }
            if (l.getLevelType() == Location.LevelType.AISLE) {
                pastAisle = true;
            }
        }

        if (binParts.isEmpty()) {
            if (!pastAisle) {
                // Nếu không có cấp AISLE, ghép toàn bộ chuỗi
                List<String> allNames = new ArrayList<>();
                for (Location l : chain) {
                    allNames.add(l.getName());
                }
                return String.join(" > ", allNames);
            } else {
                return "Toàn bộ dãy";
            }
        }
        return String.join(" > ", binParts);
    }
}
