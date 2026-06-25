package com.iecms.dto;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkuDetailDTO {

    // ── Thông số kỹ thuật ──
    private int id;
    private String code;
    private String imageUrl;
    private String productName;
    private String productCode;
    private int productId;
    private String sizeName;
    private String colorName;
    private String zoneName;
    private int minimumThreshold;
    private boolean active;
    private String brandName;
    private String seasonName;
    private String categoryName;
    private com.iecms.dto.SkuListDTO.VelocityLabel velocityLabel;
    private LocalDateTime createdAt;

    // ── 3 thẻ KPI ──
    private int stockQuantity;
    private int committedQty;

    public int getAvailableStock() {
        return Math.max(0, stockQuantity - committedQty);
    }

    public boolean isBelowThreshold() {
        return stockQuantity < minimumThreshold;
    }

    // ── Nhà cung cấp ──
    private List<SupplierInfo> suppliers;

    // ── Nhật ký kho gần đây ──
    private List<InventoryLogInfo> inventoryLogs;



    // ──────────────────────────────────────────────
    // Inner DTOs
    // ──────────────────────────────────────────────

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SupplierInfo {
        private int id;
        private String code;
        private String name;
        private String phone;
        private String email;
        private String address;

        // Thống kê chất lượng nhập hàng từ PO
        private long totalExpected;
        private long totalAccepted;
        private long totalDefective;
        private double acceptanceRate;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class InventoryLogInfo {
        private LocalDateTime createdAt;
        private String referenceCode;
        /** "PO" | "SO" | "INVENTORY_CHECK" | "MANUAL" */
        private String adjustSrc;
        /** "INCREASE" | "DECREASE" */
        private String changeType;
        private int stockBefore;
        private int stockAfter;
        private String performedByName;

        /** Số lượng thay đổi có dấu (+/-) */
        public int getChange() {
            return stockAfter - stockBefore;
        }
    }


}
