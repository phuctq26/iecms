package com.iecms.dto;

import lombok.Data;
import java.util.List;

@Data
public class POReceivingForm {
    private String poCode;
    private List<ReceivingItem> items;

    @Data
    public static class ReceivingItem {
        private String skuCode;
        private int actualQty;
        private int defectiveQty;
        private String note;
    }
}
