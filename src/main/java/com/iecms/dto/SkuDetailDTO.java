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
    private Integer locationId;
    private String locationPathIds;
    private String fullLocationPath;
    private List<LocationStepDTO> locationSteps;
    private int minimumThreshold;
    private boolean active;
    private String brandName;
    private String seasonName;
    private String categoryName;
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
        private java.math.BigDecimal latestImportPrice;
        private long totalImportedBatches;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LocationStepDTO {
        private int id;
        private String name;
        private String levelType;
    }
}

