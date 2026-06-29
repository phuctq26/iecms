package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "zone_id")
    private StorageZone storageZone; // Snapshot kệ kho lúc kiểm kê

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category; // Snapshot danh mục lúc kiểm kê

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "counted_by")
    private User countedBy; // Nhân viên thực tế đếm SKU này
}
