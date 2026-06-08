package com.iecms.service;

import com.iecms.entity.Product;
import org.springframework.data.domain.Page;

public interface ProductService {
    Page<Product> getProducts(String keyword, Boolean isActive, int page, int size);
}
