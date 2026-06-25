package com.iecms.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * DTO nhận toàn bộ dữ liệu từ form Tạo mới Sản phẩm + SKU.
 * Spring MVC bind @ModelAttribute vào object này.
 */
@Getter
@Setter
@NoArgsConstructor
public class ProductCreateForm {

    // ── Thông tin Sản phẩm ──────────────────────────────
    @NotBlank(message = "Tên sản phẩm không được để trống")
    private String productName;

    /** Mã sản phẩm (unique, ví dụ: SP001) */
    private String productCode;

    @NotNull(message = "Vui lòng chọn danh mục")
    private Integer categoryId;

    /** Mô tả sản phẩm */
    private String description;

    /** Ảnh sản phẩm upload */
    private MultipartFile imageFile;

    // ── Thiết lập mặc định cho SKU ────────────────────
    /** Code của kệ kho mặc định (ví dụ: "A1") */
    private String defaultZone;

    /** Ngưỡng tồn kho tối thiểu mặc định */
    private Integer defaultMinThreshold;

    /** Tồn kho đầu kỳ mặc định */
    private Integer defaultInitialStock;

    /** Trạng thái hoạt động */
    private boolean active;

    @NotNull(message = "Vui lòng chọn thương hiệu")
    private Integer brand;

    @NotNull(message = "Vui lòng chọn bộ sưu tập")
    private Integer collection;

    @NotNull(message = "Vui lòng chọn mùa ra mắt")
    private Integer season;

    // ── Danh sách biến thể SKU ────────────────────────
    /** Danh sách các biến thể SKU từ bảng biến thể */
    @Valid
    private List<SkuSubForm> skus;
}
