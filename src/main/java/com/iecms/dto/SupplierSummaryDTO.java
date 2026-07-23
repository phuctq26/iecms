package com.iecms.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierSummaryDTO {

    private int id;
    private String code;
    private String name;
    private boolean active;

    /** Số đơn PurchaseOrder có status = COMPLETED của NCC này */
    private long completedPoCount;

    /** Tỷ lệ hàng lỗi (%) = defectiveQty / (acceptedQty + defectiveQty) * 100 */
    private double defectRate;
}
