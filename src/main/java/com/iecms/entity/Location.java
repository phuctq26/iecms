package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "locations")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class Location {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "code", nullable = false, unique = true)
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "level_type", nullable = false)
    @Enumerated(EnumType.STRING)
    private LevelType levelType;

    // Quan hệ đệ quy: Trỏ về cấp cha (Ví dụ: Ngăn trỏ về Kệ)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Location parent;

    // Quan hệ đệ quy: Lấy danh sách các cấp con trực tiếp bên dưới
    @OneToMany(mappedBy = "parent", cascade = CascadeType.ALL)
    private List<Location> children;

    // Liên kết Nhiều-Nhiều ngược lại với SKU
    @ManyToMany(mappedBy = "locations")
    private Set<Sku> skus;

    public enum LevelType {
        WAREHOUSE, ZONE, AISLE, SHELF, LEVEL, BIN
    }
}
