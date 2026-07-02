package com.iecms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SODetail {
    private String code;
    private String partnerName;
    private String partnerCode;
    private LocalDateTime createdDate;
    private String createdBy;
    private String pickedByEmail;
    private String status;
    private String rejectReason;
    private int totalOrderedQty;
    private int totalPickedQty;
    private List<Item> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item {
        private int soItemId;
        private int skuId;
        private String skuCode;
        private String productName;
        private String sizeName;
        private String colorName;
        private String storageZoneName;
        private int orderedQty;
        private int pickedQty;
        private BigDecimal price;
        private String note;
        private boolean skuActive;
    }
}
