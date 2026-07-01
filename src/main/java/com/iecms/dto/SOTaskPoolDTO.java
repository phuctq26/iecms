package com.iecms.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SOTaskPoolDTO {
    private String code;
    private String partnerName;
    private int totalOrderedQty;
    private int totalSkuCount;
    private LocalDateTime createdAt;
    private String createdByName;
    private String status;
}
