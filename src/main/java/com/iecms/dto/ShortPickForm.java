package com.iecms.dto;

import lombok.Data;

@Data
public class ShortPickForm {
    private String soCode;
    private String skuCode;
    private int actualQty;
    private int defectiveQty;
    private String note;
}
