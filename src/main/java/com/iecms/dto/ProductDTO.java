package com.iecms.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class ProductDTO {
    private Integer id;
    private String code;
    private String name;
    private String category;
    private String imageURL;
    private String brand;
    private String season;
}
