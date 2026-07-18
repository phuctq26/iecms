package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Cấu trúc vị trí lưu kho phân tầng đệ quy:
 * WAREHOUSE → ZONE → AISLE → SHELF → LEVEL → BIN
 * (Kho)      (Khu)  (Dãy)   (Kệ)   (Tầng)  (Ngăn)
 *
 * Bảng: locations
 */
@Entity
@Table(name = "locations")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class Location {

    public enum LevelType {
        WAREHOUSE,  // Kho tổng
        ZONE,       // Khu vực (A, B, C)
        AISLE,      // Dãy
        SHELF,      // Kệ
        LEVEL,      // Tầng
        BIN         // Ngăn (cấp lá)
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    /** Mã định danh duy nhất, ví dụ: "WH-01", "ZONE-A", "AISLE-A1" */
    @Column(name = "code", nullable = false, unique = true, length = 50)
    private String code;

    /** Tên hiển thị, ví dụ: "Kho chính", "Khu A", "Dãy A1" */
    @Column(name = "name", nullable = false, length = 100)
    private String name;

    /** Cấp trong hệ thống phân tầng */
    @Enumerated(EnumType.STRING)
    @Column(name = "level_type", nullable = false, length = 20)
    private LevelType levelType;

    /** Mô tả tuỳ chọn */
    @Column(name = "description", length = 500)
    private String description;

    /** Location cha (null nếu là cấp WAREHOUSE — gốc) */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Location parent;

    /** Danh sách Location con trực tiếp */
    @OneToMany(mappedBy = "parent", fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default
    private List<Location> children = new ArrayList<>();

    /**
     * Các SKU được gán vào Location này (Many-to-Many).
     * Ánh xạ nghịch (mappedBy) — chủ quan hệ nằm ở Sku.
     */
    @ManyToMany(mappedBy = "locations", fetch = FetchType.LAZY)
    @Builder.Default
    private List<Sku> skus = new ArrayList<>();
}
