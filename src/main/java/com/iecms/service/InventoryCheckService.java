package com.iecms.service;

import com.iecms.entity.*;
import com.iecms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
public class InventoryCheckService {

    private final InventoryCheckRepository checkRepo;
    private final InventoryItemRepository itemRepo;
    private final LocationRepository locationRepository;
    private final SkuRepository skuRepo;
    private final ProductRepository productRepository;
    private final InventoryLogRepository inventoryLogRepository;

    @Transactional(readOnly = true)
    public List<InventoryCheck> getActiveChecksForStaff(User currentUser) {
        return checkRepo.findActiveChecksForStaff(
                currentUser.getId(),
                List.of(InventoryCheck.CheckStatus.COUNTING));
    }

    // ──────────────────────────────────────────────────────────────────────────
    // Phương thức tiện ích dùng chung: tìm phiếu kiểm kê theo code
    // ──────────────────────────────────────────────────────────────────────────
    private InventoryCheck findCheckByCode(String code) {
        InventoryCheck check = checkRepo.findByCode(code);
        if (check == null) {
            throw new IllegalArgumentException("Không tìm thấy phiếu kiểm kê: " + code);
        }
        return check;
    }

    @Transactional
    public void saveDraftCounts(String code, List<com.iecms.dto.SaveDraftRequest.ItemCountDTO> counts, User user) {
        InventoryCheck check = findCheckByCode(code);

        if (check.getStatus() != InventoryCheck.CheckStatus.COUNTING) {
            throw new IllegalStateException("Đợt kiểm kê phải ở trạng thái Đang đếm.");
        }

        if (check.getAssignedStaff() == null || check.getAssignedStaff().getId() != user.getId()) {
            throw new IllegalStateException("Bạn không được giao đếm phiếu kiểm kê này!");
        }

        List<InventoryItem> items = itemRepo.findByInventoryCheckIdWithDetails(check.getId());

        // Chuyển danh sách counts thành Map<itemId, DTO> để tra cứu nhanh
        Map<Integer, com.iecms.dto.SaveDraftRequest.ItemCountDTO> countMap = new HashMap<>();
        for (com.iecms.dto.SaveDraftRequest.ItemCountDTO dto : counts) {
            countMap.put(dto.getItemId(), dto);
        }

        for (InventoryItem item : items) {
            com.iecms.dto.SaveDraftRequest.ItemCountDTO dto = countMap.get(item.getId());
            if (dto != null) {
                if (dto.getActualQty() != null && dto.getActualQty() < 0) {
                    throw new IllegalArgumentException("Số lượng thực đếm không được phép nhỏ hơn 0.");
                }
                if (dto.getDefectiveQty() != null && dto.getDefectiveQty() < 0) {
                    throw new IllegalArgumentException("Số lượng hàng lỗi không được phép nhỏ hơn 0.");
                }
                item.setActualQty(dto.getActualQty());
                item.setDefectiveQty(dto.getDefectiveQty() != null ? dto.getDefectiveQty() : 0);
                item.setReason(dto.getReason());
                itemRepo.save(item);
            }
        }
    }

    @Transactional
    public void claimCheck(String code, User user) {
        InventoryCheck check = findCheckByCode(code);

        if (check.getStatus() != InventoryCheck.CheckStatus.PENDING) {
            throw new IllegalStateException("Chỉ có thể nhận đợt kiểm kê ở trạng thái Chờ kiểm.");
        }

        if (check.getAssignedStaff() != null) {
            throw new IllegalStateException("Đợt kiểm kê này đã được giao cho người khác.");
        }

        check.setAssignedStaff(user);
        check.setStatus(InventoryCheck.CheckStatus.COUNTING);
        checkRepo.save(check);
    }

    @Transactional
    public void submitCheckReport(String code, User user) {
        InventoryCheck check = findCheckByCode(code);

        if (check.getStatus() != InventoryCheck.CheckStatus.COUNTING) {
            throw new IllegalStateException("Phiếu kiểm kê phải ở trạng thái Đang đếm.");
        }

        if (check.getAssignedStaff() == null || check.getAssignedStaff().getId() != user.getId()) {
            throw new IllegalStateException("Bạn không được giao đếm phiếu kiểm kê này!");
        }

        List<InventoryItem> items = itemRepo.findByInventoryCheckIdWithDetails(check.getId());

        // Kiểm tra xem tất cả sản phẩm đã được nhập số tồn thực tế chưa
        for (InventoryItem item : items) {
            if (item.getActualQty() == null) {
                throw new IllegalStateException("Vẫn còn sản phẩm chưa nhập số liệu thực đếm.");
            }
        }

        check.setStatus(InventoryCheck.CheckStatus.REVIEWING);
        checkRepo.save(check);
    }

    @Transactional
    public String createCheck(String type, String notes, List<Integer> zoneIds, List<Integer> productIds,
            List<Integer> skuIds, User manager) {
        InventoryCheck.CheckType checkType = InventoryCheck.CheckType.valueOf(type);

        String dateStr = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd"));
        String checkCode = "ICK-" + dateStr + "-" + String.format("%05d", new Random().nextInt(100000));

        InventoryCheck header = InventoryCheck.builder()
                .code(checkCode)
                .type(checkType)
                .createdBy(manager)
                .assignedStaff(null)
                .status(InventoryCheck.CheckStatus.PENDING)
                .notes(notes)
                .build();

        List<InventoryItem> items = new ArrayList<>();

        if (checkType == InventoryCheck.CheckType.PERIODIC) {
            if (zoneIds == null || zoneIds.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 khu vực kệ kho.");
            }
            for (Integer locationId : zoneIds) {
                // Lấy danh sách tất cả Location con bên trong
                List<Location> descendants = locationRepository.findAllDescendants(locationId);

                // Lấy ID các Location con và tổ tiên vào Set độc bản
                Set<Integer> locationIdsSet = new HashSet<>();
                locationIdsSet.add(locationId);
                for (Location loc : descendants) {
                    locationIdsSet.add(loc.getId());
                }

                Location locObj = locationRepository.findById(locationId).orElse(null);
                if (locObj != null) {
                    Location p = locObj.getParent();
                    while (p != null) {
                        locationIdsSet.add(p.getId());
                        p = p.getParent();
                    }
                }

                List<Integer> locationIds = new ArrayList<>(locationIdsSet);
                List<Sku> skusInLocation = skuRepo.findActiveByLocationIds(locationIds);
                Location location = locObj;

                for (Sku sku : skusInLocation) {
                    // Kiểm tra xem SKU đã được thêm vào items chưa (tránh trùng)
                    boolean alreadyAdded = false;
                    for (InventoryItem existingItem : items) {
                        if (existingItem.getSku().getId() == sku.getId()) {
                            alreadyAdded = true;
                            break;
                        }
                    }
                    if (!alreadyAdded) {
                        Category category = null;
                        if (sku.getProduct() != null) {
                            category = sku.getProduct().getCategory();
                        }
                        items.add(InventoryItem.builder()
                                .inventoryCheck(header)
                                .sku(sku)
                                .systemQty(sku.getStockQuantity())
                                .defectiveQty(0)
                                .isAdjusted(false)
                                .location(location)
                                .category(category)
                                .build());
                    }
                }
            }
            if (items.isEmpty()) {
                throw new IllegalArgumentException("Không có SKU nào trong các khu vực đã chọn.");
            }
        } else if (checkType == InventoryCheck.CheckType.CATEGORY) {
            if (productIds == null || productIds.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 sản phẩm.");
            }
            for (Integer productId : productIds) {
                Product product = productRepository.findById(productId).orElse(null);
                if (product == null) {
                    continue;
                }
                List<Sku> skus = skuRepo.findActiveByProductId(productId);
                for (Sku sku : skus) {
                    Category category = null;
                    if (sku.getProduct() != null) {
                        category = sku.getProduct().getCategory();
                    }
                    items.add(InventoryItem.builder()
                            .inventoryCheck(header)
                            .sku(sku)
                            .systemQty(sku.getStockQuantity())
                            .defectiveQty(0)
                            .isAdjusted(false)
                            .location(null)
                            .category(category)
                            .build());
                }
            }
            if (items.isEmpty()) {
                throw new IllegalArgumentException("Không có SKU nào thuộc các sản phẩm đã chọn.");
            }
        } else if (checkType == InventoryCheck.CheckType.AD_HOC) {
            if (skuIds == null || skuIds.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 SKU.");
            }
            for (Integer skuId : skuIds) {
                Sku sku = skuRepo.findById(skuId).orElse(null);
                if (sku == null) {
                    continue;
                }
                Category category = null;
                if (sku.getProduct() != null) {
                    category = sku.getProduct().getCategory();
                }
                items.add(InventoryItem.builder()
                        .inventoryCheck(header)
                        .sku(sku)
                        .systemQty(sku.getStockQuantity())
                        .defectiveQty(0)
                        .isAdjusted(false)
                        .location(null)
                        .category(category)
                        .build());
            }
            if (items.isEmpty()) {
                throw new IllegalArgumentException("Không tìm thấy SKU hợp lệ.");
            }
        }

        header.setItems(items);
        checkRepo.save(header);
        return checkCode;
    }

    @Transactional
    public void approveAdjustments(String checkCode, User currentUser) {
        InventoryCheck check = findCheckByCode(checkCode);

        if (check.getStatus() != InventoryCheck.CheckStatus.REVIEWING) {
            throw new IllegalStateException("Phiếu kiểm kê phải ở trạng thái Chờ duyệt.");
        }

        List<InventoryItem> items = itemRepo.findByInventoryCheckIdWithDetails(check.getId());

        // 1. Kiểm tra xem tất cả các dòng hàng đã đếm xong chưa
        for (InventoryItem item : items) {
            if (item.getActualQty() == null) {
                throw new IllegalStateException("Vẫn còn dòng hàng chưa hoàn thành kiểm đếm.");
            }
        }

        // 2. Thực hiện điều chỉnh tồn kho và ghi nhật ký log
        for (InventoryItem item : items) {
            Sku sku = item.getSku();
            int stockBefore = sku.getStockQuantity();
            int stockAfter = item.getActualQty(); // Con số thực tế đếm được

            // Nếu có chênh lệch tồn kho
            if (stockBefore != stockAfter) {
                sku.setStockQuantity(stockAfter);
                skuRepo.save(sku);

                // Ghi log thay đổi kho
                InventoryLog.ChangeType changeType;
                if (stockAfter > stockBefore) {
                    changeType = InventoryLog.ChangeType.INCREASE;
                } else {
                    changeType = InventoryLog.ChangeType.DECREASE;
                }

                inventoryLogRepository.save(InventoryLog.builder()
                        .sku(sku)
                        .adjustSrc(InventoryLog.AdjustSrc.INVENTORY_CHECK)
                        .changeType(changeType)
                        .stockBefore(stockBefore)
                        .stockAfter(stockAfter)
                        .reason("Cân tồn sau kiểm kê phiếu " + check.getCode() + ". Lý do kiểm đếm: "
                                + item.getReason())
                        .referenceCode(check.getCode())
                        .performedBy(currentUser)
                        .build());
            }
            item.setAdjusted(true);
            itemRepo.save(item);
        }

        // 3. Cập nhật trạng thái phiếu tổng thành COMPLETED
        check.setStatus(InventoryCheck.CheckStatus.COMPLETED);
        check.setAdjustedAt(LocalDateTime.now());
        check.setAdjustedBy(currentUser);
        checkRepo.save(check);
    }

    @Transactional
    public void updateCheck(String checkCode, String notes, List<Integer> zoneIds, List<Integer> productIds, List<Integer> skuIds, User manager) {
        InventoryCheck header = findCheckByCode(checkCode);

        if (header.getStatus() != InventoryCheck.CheckStatus.PENDING) {
            throw new IllegalStateException("Chỉ được chỉnh sửa phiếu kiểm kê ở trạng thái Chờ kiểm.");
        }

        header.setNotes(notes);

        // Xóa sạch các phần tử cũ trong collection hiện có để kích hoạt orphanRemoval của JPA tự động DELETE trong DB
        header.getItems().clear();

        InventoryCheck.CheckType checkType = header.getType();

        if (checkType == InventoryCheck.CheckType.PERIODIC) {
            if (zoneIds == null || zoneIds.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 khu vực.");
            }
            for (Integer locationId : zoneIds) {
                List<Location> descendants = locationRepository.findAllDescendants(locationId);

                // Lấy ID các Location con và tổ tiên vào Set độc bản
                Set<Integer> locationIdsSet = new HashSet<>();
                locationIdsSet.add(locationId);
                for (Location loc : descendants) {
                    locationIdsSet.add(loc.getId());
                }

                Location locObj = locationRepository.findById(locationId).orElse(null);
                if (locObj != null) {
                    Location p = locObj.getParent();
                    while (p != null) {
                        locationIdsSet.add(p.getId());
                        p = p.getParent();
                    }
                }

                List<Integer> locationIds = new ArrayList<>(locationIdsSet);
                List<Sku> skusInLocation = skuRepo.findActiveByLocationIds(locationIds);
                Location location = locObj;

                for (Sku sku : skusInLocation) {
                    // Kiểm tra SKU đã được thêm vào chưa (tránh trùng lặp)
                    boolean alreadyAdded = false;
                    for (InventoryItem existingItem : header.getItems()) {
                        if (existingItem.getSku().getId() == sku.getId()) {
                            alreadyAdded = true;
                            break;
                        }
                    }
                    if (!alreadyAdded) {
                        Category category = null;
                        if (sku.getProduct() != null) {
                            category = sku.getProduct().getCategory();
                        }
                        header.getItems().add(InventoryItem.builder()
                                .inventoryCheck(header)
                                .sku(sku)
                                .systemQty(sku.getStockQuantity())
                                .defectiveQty(0)
                                .isAdjusted(false)
                                .location(location)
                                .category(category)
                                .build());
                    }
                }
            }
            if (header.getItems().isEmpty()) {
                throw new IllegalArgumentException("Không có SKU nào trong các khu vực đã chọn.");
            }
        } else if (checkType == InventoryCheck.CheckType.CATEGORY) {
            if (productIds == null || productIds.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 sản phẩm.");
            }
            for (Integer productId : productIds) {
                Product product = productRepository.findById(productId).orElse(null);
                if (product == null) {
                    continue;
                }
                List<Sku> skus = skuRepo.findActiveByProductId(productId);
                for (Sku sku : skus) {
                    Category category = null;
                    if (sku.getProduct() != null) {
                        category = sku.getProduct().getCategory();
                    }
                    header.getItems().add(InventoryItem.builder()
                            .inventoryCheck(header)
                            .sku(sku)
                            .systemQty(sku.getStockQuantity())
                            .defectiveQty(0)
                            .isAdjusted(false)
                            .location(null)
                            .category(category)
                            .build());
                }
            }
            if (header.getItems().isEmpty()) {
                throw new IllegalArgumentException("Không có SKU nào thuộc các sản phẩm đã chọn.");
            }
        } else if (checkType == InventoryCheck.CheckType.AD_HOC) {
            if (skuIds == null || skuIds.isEmpty()) {
                throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 SKU.");
            }
            for (Integer skuId : skuIds) {
                Sku sku = skuRepo.findById(skuId).orElse(null);
                if (sku == null) {
                    continue;
                }
                Category category = null;
                if (sku.getProduct() != null) {
                    category = sku.getProduct().getCategory();
                }
                header.getItems().add(InventoryItem.builder()
                        .inventoryCheck(header)
                        .sku(sku)
                        .systemQty(sku.getStockQuantity())
                        .defectiveQty(0)
                        .isAdjusted(false)
                        .location(null)
                        .category(category)
                        .build());
            }
            if (header.getItems().isEmpty()) {
                throw new IllegalArgumentException("Không tìm thấy SKU hợp lệ.");
            }
        }

        checkRepo.save(header);
    }

    @Transactional
    public void deleteCheck(String checkCode) {
        InventoryCheck header = findCheckByCode(checkCode);

        if (header.getStatus() != InventoryCheck.CheckStatus.PENDING) {
            throw new IllegalStateException("Chỉ được xóa phiếu kiểm kê ở trạng thái Chờ kiểm.");
        }

        // Xóa items trước
        itemRepo.deleteByInventoryCheckId(header.getId());
        // Xóa header
        checkRepo.delete(header);
    }
}
