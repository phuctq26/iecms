package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;

@Entity
@Table(name = "purchase_order_items",
        uniqueConstraints = @UniqueConstraint(name = "uq_poi_po_sku", columnNames = {"purchase_order_id", "sku_id"}))
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
public class PurchaseOrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "purchase_order_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sku_id", nullable = false)
    private Sku sku;

    @Column(name = "expected_qty", nullable = false)
    private int expectedQty;

    @Column(name = "accepted_qty", nullable = false)
    private int acceptedQty;

    @Column(name = "defective_qty", nullable = false)
    private int defectiveQty;

    @Column(name = "price", precision = 15, scale = 2)
    private BigDecimal price;

    @Column(name = "note", columnDefinition = "TEXT")
    private String note;
}
