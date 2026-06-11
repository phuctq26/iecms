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

    private String code;
    private Integer colorId;
    private Integer sizeId;

    @NotBlank(message = "Kệ kho của biến thể không được để trống")
    private String zoneCode;

    @NotNull(message = "Tồn kho đầu kỳ không được để trống")
    @Min(value = 0, message = "Tồn đầu kỳ phải lớn hơn hoặc bằng 0")
    private Integer initialStock;

    @NotNull(message = "Tồn tối thiểu không được để trống")
    @Min(value = 0, message = "Tồn tối thiểu phải lớn hơn hoặc bằng 0")
    private Integer minThreshold;

    @NotNull(message = "Vui lòng đăng tải ảnh cho từng biến thể")
    private MultipartFile imageFile;
}
