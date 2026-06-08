package com.iecms.dto;

import lombok.*;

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

    /** "SAFE" hoặc "LOW" — tính từ stockQuantity vs minimumThreshold */
    private String stockStatus;

    private boolean active;

    /** Tiện ích: trả về text hiển thị tiếng Việt */
    public String getStockStatusLabel() {
        return "LOW".equals(stockStatus) ? "Cảnh báo tồn thấp" : "An toàn";
    }
}
