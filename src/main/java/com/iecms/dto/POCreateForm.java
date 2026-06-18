package com.iecms.dto;


import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

@Data
public class POCreateForm {
    private String poCode;
    private Integer supplierId;
    private String createdBy;
    private String createdDate;

    private List<POItem> items;

    @Data
    public static class POItem {
        private Integer skuId;
        private Integer quantity;
        private BigDecimal price;
        private String note;       
    }
}
