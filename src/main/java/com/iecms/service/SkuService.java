package com.iecms.service;

import com.iecms.dto.SkuDetailDTO;
import com.iecms.dto.SkuListDTO;
import com.iecms.entity.*;
import com.iecms.repository.*;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class SkuService {

    private final SkuRepository skuRepository;
    private final InventoryLogRepository inventoryLogRepository;
    private final SkuSupplierRepository skuSupplierRepository;
    private final SalesOrderItemRepository salesOrderItemRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;

    public Page<SkuListDTO> findSkusFiltered(String keyword, Integer zoneId, String stockStatus, Boolean active,
            Integer brandId, Integer seasonId, Integer categoryId, Pageable pageable) {

        String normalizedKeyword = (keyword != null && keyword.isBlank()) ? null : keyword;
        String normalizedStock = (stockStatus != null && stockStatus.isBlank()) ? null : stockStatus;

        Page<Sku> skuPage = skuRepository.findSkusFiltered(normalizedKeyword, zoneId, normalizedStock, active,
                brandId, seasonId, categoryId, pageable);
        List<Integer> skuIds = skuPage.getContent().stream()
                .map(Sku::getId)
                .collect(Collectors.toList());
        Map<Integer, Integer> committedMap = new HashMap<>();
        if (!skuIds.isEmpty()) {
            committedMap = salesOrderItemRepository.findCommittedQuantitiesBySkuIds(skuIds)
                    .stream().collect(Collectors.toMap(
                            row -> (Integer) row[0],
                            row -> ((Number) row[1]).intValue()));
        }
        final Map<Integer, Integer> finalCommittedMap = committedMap;

        return skuPage.map(sku -> {
            int committed = finalCommittedMap.getOrDefault(sku.getId(), 0);

            SkuListDTO dto = mapToListDTO(sku);
            dto.setCommittedQty(committed);
            return dto;
        });
    }

    public Map<Integer, Integer> getCommittedQty(List<Integer> skuIds) {
        Map<Integer, Integer> committedMap = new HashMap<>();
        if (!skuIds.isEmpty()) {
            committedMap = salesOrderItemRepository.findCommittedQuantitiesBySkuIds(skuIds)
                    .stream().collect(Collectors.toMap(
                            row -> (Integer) row[0],
                            row -> ((Number) row[1]).intValue()));
        }

        return committedMap;
    }

    public List<Long> countNumColorAndSize(String keyword, Integer zoneId, String stockStatus, Boolean active,
            Integer brandId, Integer seasonId, Integer categoryId) {
        String normalizedKeyword = (keyword != null && keyword.isBlank()) ? null : keyword;
        String normalizedStock = (stockStatus != null && stockStatus.isBlank()) ? null : stockStatus;

        List<Integer> SkusId = skuRepository.findSkusIdFiltered(normalizedKeyword, zoneId, normalizedStock, active,
                brandId, seasonId, categoryId);
        long numOfColor = skuRepository.findNumberOfColor(SkusId);
        long numOfSize = skuRepository.findNumberOfSize(SkusId);
        return List.of(numOfColor, numOfSize);
    }

    // ──────────────────────────────────────────────
    // SKU Detail
    // ──────────────────────────────────────────────

    public SkuDetailDTO getSkuDetail(int skuId) {
        return getSkuDetail(skuId, null, null);
    }

    public SkuDetailDTO getSkuDetail(int skuId, String startDateStr, String endDateStr) {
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

        // Parse ngày lọc
        java.time.LocalDateTime startDateTime = null;
        java.time.LocalDateTime endDateTime = null;
        if (startDateStr != null && !startDateStr.isBlank()) {
            try {
                startDateTime = java.time.LocalDate.parse(startDateStr.trim()).atStartOfDay();
            } catch (Exception e) {
                log.warn("Lỗi parse startDate: {}", startDateStr);
            }
        }
        if (endDateStr != null && !endDateStr.isBlank()) {
            try {
                endDateTime = java.time.LocalDate.parse(endDateStr.trim()).atTime(23, 59, 59, 999999999);
            } catch (Exception e) {
                log.warn("Lỗi parse endDate: {}", endDateStr);
            }
        }

        Map<Integer, Long> importedBatchesMap = new HashMap<>();
        Map<Integer, BigDecimal> priceMap = new HashMap<>();

        if (!supplierIds.isEmpty()) {
            importedBatchesMap = purchaseOrderItemRepository
                    .getSupplierImportedPOCountWithTimeFilter(supplierIds, skuId, startDateTime, endDateTime)
                    .stream()
                    .collect(Collectors.toMap(
                            row -> (Integer) row[0],
                            row -> (Long) row[1]));

            priceMap = purchaseOrderItemRepository
                    .findLatestImportPriceWithTimeFilter(supplierIds, skuId, startDateTime, endDateTime)
                    .stream()
                    .collect(Collectors.toMap(
                            row -> (Integer) row[0],
                            row -> (BigDecimal) row[1]));
        }

        final Map<Integer, Long> finalImportedBatchesMap = importedBatchesMap;
        final Map<Integer, BigDecimal> finalPriceMap = priceMap;

        List<SkuDetailDTO.SupplierInfo> suppliers = skuSuppliers.stream()
                .map(ss -> {
                    Supplier sup = ss.getSupplier();
                    long importedBatches = finalImportedBatchesMap.getOrDefault(sup.getId(), 0L);
                    BigDecimal latestPrice = finalPriceMap.get(sup.getId());

                    return SkuDetailDTO.SupplierInfo.builder()
                            .id(sup.getId())
                            .code(sup.getCode())
                            .name(sup.getName())
                            .phone(sup.getPhone())
                            .email(sup.getEmail())
                            .address(sup.getAddress())
                            .totalImportedBatches(importedBatches)
                            .latestImportPrice(latestPrice)
                            .build();
                })
                .collect(Collectors.toList());

        // Sắp xếp nhà cung cấp tăng dần theo giá nhập mới nhất
        suppliers.sort((s1, s2) -> {
            BigDecimal p1 = s1.getLatestImportPrice();
            BigDecimal p2 = s2.getLatestImportPrice();
            if (p1 == null && p2 == null)
                return 0;
            if (p1 == null)
                return 1;
            if (p2 == null)
                return -1;
            return p1.compareTo(p2);
        });

        // 5. Build DTO chính — lấy tên vị trí và phân tầng vị trí đầy đủ
        Location currentLoc = (sku.getLocations() != null && !sku.getLocations().isEmpty())
                ? sku.getLocations().iterator().next()
                : null;

        List<Integer> pathIds = new ArrayList<>();
        List<String> pathNames = new ArrayList<>();
        List<SkuDetailDTO.LocationStepDTO> locationSteps = new ArrayList<>();
        Location temp = currentLoc;
        while (temp != null) {
            pathIds.add(0, temp.getId());
            pathNames.add(0, temp.getName());
            locationSteps.add(0, SkuDetailDTO.LocationStepDTO.builder()
                    .id(temp.getId())
                    .name(temp.getName())
                    .levelType(temp.getLevelType() != null ? temp.getLevelType().name() : "")
                    .build());
            temp = temp.getParent();
        }

        String fullLocationPath = pathNames.isEmpty() ? "Chưa phân vị trí" : String.join(" > ", pathNames);
        Integer locationId = currentLoc != null ? currentLoc.getId() : null;
        String locationPathIds = pathIds.toString();

        String locationName = buildZoneDisplayName(sku.getLocations());
        return SkuDetailDTO.builder()
                .id(sku.getId())
                .code(sku.getCode())
                .imageUrl(sku.getImageUrl())
                .productName(sku.getProduct().getName())
                .productCode(sku.getProduct().getCode())
                .productId(sku.getProduct().getId())
                .sizeName(sku.getSize().getName())
                .colorName(sku.getColor().getName())
                .zoneName(locationName)
                .locationId(locationId)
                .locationPathIds(locationPathIds)
                .fullLocationPath(fullLocationPath)
                .locationSteps(locationSteps)
                .minimumThreshold(sku.getMinimumThreshold())
                .active(sku.isActive())
                .brandName(sku.getProduct().getBrand() != null ? sku.getProduct().getBrand().getName() : null)
                .seasonName(sku.getProduct().getSeason() != null ? sku.getProduct().getSeason().getName() : null)
                .categoryName(sku.getProduct().getCategory() != null ? sku.getProduct().getCategory().getName() : null)
                .createdAt(sku.getCreatedAt())
                .stockQuantity(sku.getStockQuantity())
                .committedQty(committedQty)
                .suppliers(suppliers)
                .build();
    }

    @Transactional
    public void saveAllSkus(List<Sku> skus) {
        skuRepository.saveAll(skus);
    }

    private SkuListDTO mapToListDTO(Sku sku) {
        String status = sku.getStockQuantity() >= sku.getMinimumThreshold() ? "SAFE" : "LOW";
        String locationName = buildZoneDisplayName(sku.getLocations());
        return SkuListDTO.builder()
                .id(sku.getId())
                .code(sku.getCode())
                .imageUrl(sku.getImageUrl())
                .productName(sku.getProduct().getName())
                .productCode(sku.getProduct().getCode())
                .brandName(sku.getProduct().getBrand() != null ? sku.getProduct().getBrand().getName() : null)
                .seasonName(sku.getProduct().getSeason() != null ? sku.getProduct().getSeason().getName() : null)
                .categoryName(sku.getProduct().getCategory() != null ? sku.getProduct().getCategory().getName() : null)
                .sizeName(sku.getSize().getName())
                .colorName(sku.getColor().getName())
                .stockQuantity(sku.getStockQuantity())
                .minimumThreshold(sku.getMinimumThreshold())
                .zoneName(locationName)
                .stockStatus(status)
                .active(sku.isActive())
                .build();
    }

    public List<Sku> getSkusByProductId(int id) {
        return skuRepository.findByProductId(id);
    }

    public Sku getSkuById(int skuId) {
        return skuRepository.findById(skuId).orElseThrow();
    }

    /**
     * Hàm tiện ích: Chuyển Set<Location> sang chuỗi tên hiển thị.
     * Ưu tiên hiển thị Location cấp ZONE, nếu không có thì dùng tên đầu tiên.
     * Trả về "Chưa phân khu" nếu locations rỗng.
     */
    public static String buildLocationDisplayName(Set<Location> locations) {
        if (locations == null || locations.isEmpty()) {
            return "Chưa phân khu";
        }
        // Chuyển Set thành List để sắp xếp
        List<Location> locationList = new ArrayList<>(locations);
        // Sắp xếp theo thứ tự cấp (ZONE trước, BIN sau)
        locationList.sort(Comparator.comparingInt(l -> l.getLevelType().ordinal()));
        // Ghép tên các cấp lại bằng dấu "; "
        List<String> nameList = new ArrayList<>();
        for (Location loc : locationList) {
            nameList.add(loc.getName());
        }
        return String.join("; ", nameList);
    }


    public static String buildZoneDisplayName(Set<Location> locations) {
        if (locations == null || locations.isEmpty()) {
            return "Chưa phân khu";
        }
        return locations.stream()
                .map(l -> {
                    Location temp = l;
                    while (temp != null && temp.getLevelType() != Location.LevelType.ZONE) {
                        temp = temp.getParent();
                    }
                    return temp != null ? temp.getName() : l.getName();
                })
                .distinct()
                .collect(Collectors.joining("; "));
    }
}
