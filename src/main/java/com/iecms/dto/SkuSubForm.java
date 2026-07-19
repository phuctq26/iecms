package com.iecms.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

// Khai báo các thư viện validation cần thiết
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;

@Getter
@Setter
@NoArgsConstructor
public class SkuSubForm {

    private Integer id;
    private String code;
    private Integer colorId;
    private Integer sizeId;

    /** ID của Location (cấp ZONE) được gán cho SKU này. */
    private Integer locationId;

    // initialStock đã bị bỏ — controller mặc định stockQuantity = 0 khi tạo mới

    @Min(value = 0, message = "Tồn tối thiểu phải lớn hơn hoặc bằng 0")
    private Integer minThreshold;

    private MultipartFile imageFile;
}
