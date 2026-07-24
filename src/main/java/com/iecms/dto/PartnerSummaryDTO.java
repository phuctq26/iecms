package com.iecms.dto;

import com.iecms.entity.Partner;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PartnerSummaryDTO {

    private int id;
    private String code;
    private String name;
    private Partner.PartnerType type;
    private String contactName;
    private String address;
    private boolean active;

    /** Số SO trạng thái COMPLETED của đối tác này */
    private long completedSoCount;

    /** Tổng số lượng sản phẩm đã xuất thành công (SUM ordered_qty của SO COMPLETED) */
    private long totalItemsSold;
}
