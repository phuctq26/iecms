package com.iecms.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class SOCreateForm {
    private String soCode;
    private Integer partnerId;
    private String createdBy;
    private String createdDate;
    private List<SOItemForm> items;

    @Data
    public static class SOItemForm {
        private Integer skuId;
        private Integer quantity;
        private BigDecimal price;
        private String note;
    }
}