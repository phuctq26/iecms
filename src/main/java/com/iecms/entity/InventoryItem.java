package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.List;
import java.util.ArrayList;
import java.util.stream.Collectors;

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
}
