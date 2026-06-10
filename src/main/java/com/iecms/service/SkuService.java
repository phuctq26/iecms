package com.iecms.service;

import com.iecms.dto.SkuDetailDTO;
import com.iecms.dto.SkuListDTO;
import com.iecms.entity.Sku;
import com.iecms.entity.SkuSupplier;
import com.iecms.entity.StorageZone;
import com.iecms.entity.Supplier;
import com.iecms.repository.*;

import jakarta.persistence.EntityNotFoundException;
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
        private final InventoryLogRepository inventoryLogRepository;
        private final SkuSupplierRepository skuSupplierRepository;
        private final SalesOrderItemRepository salesOrderItemRepository;
        private final PurchaseOrderItemRepository purchaseOrderItemRepository;

        public Page<SkuListDTO> findSkusFiltered(String keyword, Integer zoneId, String stockStatus, Boolean active,
                        Pageable pageable) {
                // 1. Lấy trang thực thể SKU từ DB kèm các bộ lọc
                Page<Sku> skuPage = skuRepository.findSkusFiltered(
                                (keyword != null && keyword.isBlank()) ? null : keyword,
                                zoneId,
                                (stockStatus != null && stockStatus.isBlank()) ? null : stockStatus,
                                active,
                                pageable);
            // 2. Lấy committed quantities cho danh sách SKU IDs trên trang này
            List<Integer> skuIds = skuPage.getContent().stream()
                    .map(Sku::getId)
                    .collect(Collectors.toList());

            Map<Integer, Integer> committedMap = java.util.Map.of();
            if (!skuIds.isEmpty()) {
                committedMap = salesOrderItemRepository.findCommittedQuantitiesBySkuIds(skuIds)
                        .stream()
                        .collect(Collectors.toMap(
                                row -> (Integer) row[0],
                                row -> ((Number) row[1]).intValue()
                        ));
            }

            // 3. Map sang DTO
            Map<Integer, Integer> finalCommittedMap = committedMap;
            return skuPage.map(sku -> {
                int committed = finalCommittedMap.getOrDefault(sku.getId(), 0);
                SkuListDTO dto = mapToListDTO(sku);
                dto.setCommittedQty(committed);
                return dto;
            });
        }
        // ──────────────────────────────────────────────
        // SKU Detail
        // ──────────────────────────────────────────────

        public SkuDetailDTO getSkuDetail(int skuId) {

                // 1. Load SKU (throw 404 nếu không tồn tại)
                Sku sku = skuRepository.findByIdWithRelations(skuId)
                                .orElseThrow(() -> new EntityNotFoundException("Không tìm thấy SKU với ID: " + skuId));

                // 2. Committed qty cho SKU này
                int committedQty = salesOrderItemRepository.findCommittedQtyBySkuId(skuId);

                // 3. Danh sách nhà cung cấp
                List<SkuSupplier> skuSuppliers = skuSupplierRepository.findBySkuId(skuId);
                List<Integer> supplierIds = skuSuppliers.stream()
                                .map(ss -> ss.getSupplier().getId())
                                .collect(Collectors.toList());

                Map<Integer, Object[]> statsMap = Map.of();
                if (!supplierIds.isEmpty()) {
                        statsMap = purchaseOrderItemRepository.getSupplierAcceptanceStats(supplierIds)
                                        .stream()
                                        .collect(Collectors.toMap(
                                                        row -> (Integer) row[0],
                                                        row -> row));
                }

                Map<Integer, Object[]> finalStatsMap = statsMap;
                List<SkuDetailDTO.SupplierInfo> suppliers = skuSuppliers.stream()
                                .map(ss -> {
                                        Supplier sup = ss.getSupplier();
                                        Object[] stats = finalStatsMap.get(sup.getId());
                                        long expected = stats != null ? (Long) stats[1] : 0L;
                                        long accepted = stats != null ? (Long) stats[2] : 0L;
                                        long defective = stats != null ? (Long) stats[3] : 0L;
                                        double rate = expected > 0 ? (accepted * 100.0 / expected) : 100.0;

                                        return SkuDetailDTO.SupplierInfo.builder()
                                                        .id(sup.getId())
                                                        .code(sup.getCode())
                                                        .name(sup.getName())
                                                        .phone(sup.getPhone())
                                                        .email(sup.getEmail())
                                                        .address(sup.getAddress())
                                                        .totalExpected(expected)
                                                        .totalAccepted(accepted)
                                                        .totalDefective(defective)
                                                        .acceptanceRate(rate)
                                                        .build();
                                })
                                .collect(Collectors.toList());

            // Sắp xếp giảm dần theo tỷ lệ chấp nhận, nếu bằng nhau thì theo tổng kỳ vọng
            suppliers.sort((s1, s2) -> {
                int cmp = Double.compare(s2.getAcceptanceRate(), s1.getAcceptanceRate());
                if (cmp != 0) {
                    return cmp;
                }
                return Long.compare(s2.getTotalExpected(), s1.getTotalExpected());
            });
                // 4. Nhật ký kho gần đây (top 5)
                List<SkuDetailDTO.InventoryLogInfo> logs = inventoryLogRepository.findTop5BySkuId(skuId)
                                .stream()
                                .map(log -> SkuDetailDTO.InventoryLogInfo.builder()
                                                .createdAt(log.getCreatedAt())
                                                .referenceCode(log.getReferenceCode())
                                                .adjustSrc(log.getAdjustSrc().name())
                                                .changeType(log.getChangeType().name())
                                                .stockBefore(log.getStockBefore())
                                                .stockAfter(log.getStockAfter())
                                                .performedByName(log.getPerformedBy().getFullName())
                                                .build())
                                .collect(Collectors.toList());

                // 5. Build DTO chính
                StorageZone zone = sku.getStorageZone();
                return SkuDetailDTO.builder()
                                .id(sku.getId())
                                .code(sku.getCode())
                                .imageUrl(sku.getImageUrl())
                                .productName(sku.getProduct().getName())
                                .productCode(sku.getProduct().getCode())
                                .productId(sku.getProduct().getId())
                                .sizeName(sku.getSize().getName())
                                .colorName(sku.getColor().getName())
                                .zoneName(zone != null ? zone.getName() : "Chưa phân khu")
                                .minimumThreshold(sku.getMinimumThreshold())
                                .active(sku.isActive())
                                .createdAt(sku.getCreatedAt())
                                .stockQuantity(sku.getStockQuantity())
                                .committedQty(committedQty)
                                .suppliers(suppliers)
                                .inventoryLogs(logs)
                                .build();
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
