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
public class POReceivingDetailDTO {
    private String code;
    private String supplierName;
    private int totalOrderedQty;
    private LocalDateTime createdDate;
    private String status;
    private List<ItemDTO> items;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ItemDTO {
        private String skuCode;
        private String productName;
        private String sizeName;
        private String colorName;
        private int orderedQty;
        private String storageZoneName;
    }
}
