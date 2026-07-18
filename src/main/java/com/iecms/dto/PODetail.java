package com.iecms.dto;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

@Getter
@Builder
public class PODetail {
    private String code;
    private String supplierName;
    private String supplierCode;
    private String createdAt;
    private String createdBy;
    private String receivedBy;
    private String status;
    private String rejectReason;
    private int totalExpectedQty;
    private int totalAcceptedQty;
    private int totalDefectiveQty;
    private List<Item> items;

    @Getter
    @Setter
    @Builder
    public static class Item {
        private String productName;
        private int skuId;
        private String skuCode;
        private int expectedQty;
        private int acceptedQty;
        private int defectiveQty;
        private BigDecimal price;
        private String note;
        private String colorName;
        private String sizeName;
        private String storageZoneName;
    }
}
