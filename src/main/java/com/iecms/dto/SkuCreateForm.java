package com.iecms.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * DTO nhận dữ liệu từ form Thêm mới biến thể SKU cho một sản phẩm hiện có.
 */
@Getter
@Setter
@NoArgsConstructor
public class SkuCreateForm {

    private Integer productId;
    /** ID của Location (cấp ZONE) mặc định cho tất cả SKU thuộc sản phẩm này. */
    private Integer defaultLocationId;
    private Integer defaultMinThreshold;
    private boolean active;
    private List<SkuSubForm> skus;
}
