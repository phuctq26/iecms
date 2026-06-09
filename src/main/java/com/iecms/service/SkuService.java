package com.iecms.service;

import com.iecms.dto.SkuListDTO;
import com.iecms.entity.Sku;
import com.iecms.entity.StorageZone;
import com.iecms.repository.SkuRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class SkuService {

    private final SkuRepository skuRepository;

    public Page<SkuListDTO> findSkusFiltered(String keyword, Integer zoneId, String stockStatus, Pageable pageable) {
        // 1. Lấy trang thực thể SKU từ DB kèm các bộ lọc
        Page<Sku> skuPage = skuRepository.findSkusFiltered(
                (keyword != null && keyword.isBlank()) ? null : keyword,
                zoneId,
                (stockStatus != null && stockStatus.isBlank()) ? null : stockStatus,
                pageable
        );
        // 2. Chuyển đổi Page<Sku> sang Page<SkuListDTO>
        return skuPage.map(sku -> mapToListDTO(sku));
    }
    private SkuListDTO mapToListDTO(Sku sku) {
        String status = sku.getStockQuantity() >= sku.getMinimumThreshold() ? "SAFE" : "LOW";
        StorageZone zone = sku.getStorageZone();
        return SkuListDTO.builder()
                .id(sku.getId())
                .code(sku.getCode())
                .imageUrl(sku.getImageUrl())
                .productName(sku.getProduct().getName())
                .productCode(sku.getProduct().getCode())
                .sizeName(sku.getSize().getName())
                .colorName(sku.getColor().getName())
                .stockQuantity(sku.getStockQuantity())
                .minimumThreshold(sku.getMinimumThreshold())
                .zoneName(zone != null ? zone.getName() : "Chưa phân khu")
                .stockStatus(status)
                .active(sku.isActive())
                .build();
    }
}
