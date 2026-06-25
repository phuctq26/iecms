package com.iecms.dto;

import lombok.*;
import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SkuListDTO {

    private int id;
    private String code;
    private String imageUrl;
    private String productName;
    private String productCode;
    private String sizeName;
    private String colorName;
    private int stockQuantity;
    private int minimumThreshold;
    private String zoneName;
    private int committedQty;
    private BigDecimal latestImportPrice;
    private String brandName;
    private String seasonName;
    private String categoryName;

    /** "SAFE" hoặc "LOW" — tính từ stockQuantity vs minimumThreshold */
    private String stockStatus;

    private boolean active;
    private VelocityLabel velocityLabel;

    public int getAvailableStock() {
        return Math.max(0, stockQuantity - committedQty);
    }

    /** Tiện ích: trả về text hiển thị tiếng Việt */
    public String getStockStatusLabel() {
        return "LOW".equals(stockStatus) ? "Dưới định mức" : "An toàn";
    }

    public enum VelocityLabel {
        FAST_MOVING, SLOW_MOVING, DEAD_STOCK, NOT_SOLD
    }
}
