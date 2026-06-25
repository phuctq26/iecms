package com.iecms.dto;

import lombok.Data;

import java.util.List;

@Data
public class SOPickingForm {
    private String soCode;
    private List<PickingItem> items;

    @Data
    public static class PickingItem {
        private String skuCode;
        private int pickedQty;
        private String note;
    }
}
