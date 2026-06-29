package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Formula;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "inventory_checks")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@ToString(exclude = { "items", "createdBy", "assignedStaff" })
public class InventoryCheck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Column(name = "code", nullable = false, unique = true)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private CheckType type; // PERIODIC, CATEGORY, AD_HOC



    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_staff") // Cho phép null để nhân viên tự nhận sau
    private User assignedStaff;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private CheckStatus status; // PENDING, COUNTING, REVIEWING, COMPLETED, CANCELED

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

    @Column(name = "adjusted_at")
    private LocalDateTime adjustedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "adjusted_by") // Chấp nhận NULL khi chưa được duyệt
    private User adjustedBy;

    @Formula("(SELECT COUNT(*) FROM inventory_items ii WHERE ii.inventory_check_id = id)")
    private int itemCount;

    @OneToMany(mappedBy = "inventoryCheck", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<InventoryItem> items;

    public enum CheckStatus {
        PENDING, COUNTING, REVIEWING, COMPLETED, CANCELED
    }

    public enum CheckType {
        PERIODIC, CATEGORY, AD_HOC
    }

}
