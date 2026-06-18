package com.iecms.service;

import com.iecms.entity.Product;
import com.iecms.entity.Sku;
import com.iecms.repository.ProductRepository;
import com.iecms.repository.SkuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {


    private final ProductRepository productRepository;
    private final SkuRepository skuRepository;

    @Transactional
    public void saveProductWithSkus(Product product, List<Sku> skus) {
        save(product);
        if (skus != null && !skus.isEmpty()) {
            for (Sku sku : skus) {
                sku.setProduct(product); // Gán khóa ngoại product vào từng SKU
            }
            // Lưu toàn bộ SKU bằng Batch Save
            skuRepository.saveAll(skus);
        }
    }

    public Page<Product> getProducts(String keyword, Boolean isActive, int page, int size) {
        // Spring Data JPA tính page từ 0
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by("createdAt").descending());

        // Cắt khoảng trắng và xử lý logic cho keyword
        String searchKeyword = (keyword != null && !keyword.trim().isEmpty()) ? keyword.trim() : null;

        return productRepository.searchAndFilterProducts(searchKeyword, isActive, pageable);
    }

    public Product findById(Integer id) {
        return productRepository.findById(id).orElse(null);
    }

    public void save(Product product) {
        if (product.getName() != null) {
            String cleaned = java.text.Normalizer.normalize(product.getName().trim(), java.text.Normalizer.Form.NFC);
            cleaned = cleaned.replace("\u00A0", " ").trim();
            cleaned = cleaned.replaceAll("\\s+", " ");
            product.setName(cleaned);
        }
        if (product.getCode() == null || product.getCode().trim().isEmpty()) {
            product.setCode(getNextProductCode());
        }
        productRepository.save(product);
    }

    public String getNextProductCode() {
        java.util.List<String> codes = productRepository.findProductCodesWithPrefix();
        int maxNum = 0;
        for (String code : codes) {
            if (code != null && code.length() > 4) {
                try {
                    int num = Integer.parseInt(code.substring(4));
                    if (num > maxNum) {
                        maxNum = num;
                    }
                } catch (NumberFormatException e) {
                    // Bỏ qua mã không phải số sequential hợp lệ
                }
            }
        }
        return "PROD" + String.format("%03d", maxNum + 1);
    }

    public boolean existsByName(String name) {
        if (name == null)
            return false;
        String cleaned = java.text.Normalizer.normalize(name.trim(), java.text.Normalizer.Form.NFC);
        cleaned = cleaned.replace("\u00A0", " ").trim();
        cleaned = cleaned.replaceAll("\\s+", " ");
        return productRepository.existsByNameIgnoreCaseAndTrimmed(cleaned);
    }

    public boolean existsByNameAndIdNot(String name, Integer id) {
        if (name == null || id == null)
            return false;
        String cleaned = java.text.Normalizer.normalize(name.trim(), java.text.Normalizer.Form.NFC);
        cleaned = cleaned.replace("\u00A0", " ").trim();
        cleaned = cleaned.replaceAll("\\s+", " ");
        return productRepository.existsByNameIgnoreCaseAndTrimmedAndIdNot(cleaned, id);
    }

    public List<Product> getAllActiveProduct() {
        return productRepository.findAllActiveProducts();
    }
}