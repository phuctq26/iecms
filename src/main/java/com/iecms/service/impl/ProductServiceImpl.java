package com.iecms.service.impl;

import com.iecms.entity.Product;
import com.iecms.repository.ProductRepository;
import com.iecms.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;

    @Override
    public Page<Product> getProducts(String keyword, Boolean isActive, int page, int size) {
        // Spring Data JPA tính page từ 0
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("createdAt").descending());

        // Cắt khoảng trắng và xử lý logic cho keyword
        String searchKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;

        return productRepository.searchAndFilterProducts(searchKeyword, isActive, pageable);
    }
}