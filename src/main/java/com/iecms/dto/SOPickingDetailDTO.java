package com.iecms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SOPickingDetailDTO {
    private String code;
    private String partnerName;
    private int totalOrderedQty;
    private LocalDateTime createdDate;
    private String status;
    private String pickedByEmail;
    private List<ItemDTO> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemDTO {
        private int soItemId;
        private String skuCode;
        private String productName;
        private String sizeName;
        private String colorName;
        private String storageZoneName;
        private int orderedQty;
        private int pickedQty;
        private boolean skuActive;
    }
}
