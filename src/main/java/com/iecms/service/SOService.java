package com.iecms.service;

import com.iecms.dto.SODetail;
import com.iecms.dto.SOTaskPoolDTO;
import com.iecms.dto.SOPickingForm;
import com.iecms.entity.*;
import com.iecms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SOService {
    private final SORepository soRepo;
    private final SalesOrderItemRepository soItemRepo;
    private final SalesOrderItemRepository soItemRepository;
    private final UserRepository userRepository;
    private final InventoryLogRepository inventoryLogRepository;
    private final SkuRepository skuRepository;
    private final InventoryCheckRepository inventoryCheckRepository;
    private final SystemLogRepository systemLogRepository; // Use SystemLogRepository if SoLog isn't available
    private final NotificationService notificationService;

    public Page<SalesOrder> getAllSOPaged(int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        return soRepo.findAllPaged(pageable);

    }

    public Page<SalesOrder> getAllSOFiltered(String searchQuery, String statusFilter, LocalDate startDate, LocalDate endDate, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        SalesOrder.SoStatus status = null;
        if (statusFilter != null && !statusFilter.trim().isEmpty()) {
            status = SalesOrder.SoStatus.valueOf(statusFilter.trim());
        }

        LocalDateTime startDateTime = (startDate != null) ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = (endDate != null) ? endDate.atTime(LocalTime.MAX) : null;

        return soRepo.findByFilters(searchQuery, status, startDateTime, endDateTime, pageable);
    }

    @Transactional(readOnly = true)
    public List<SOTaskPoolDTO> getApprovedSOsForStaff(String username) {
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));

        List<Object[]> rows = soRepo.findApprovedSOsWithStats(
                user.getId(),
                List.of(SalesOrder.SoStatus.PICKING, SalesOrder.SoStatus.PICKED));

        return rows.stream().map(row -> {
            String code = (String) row[0];
            String partnerName = (String) row[1];
            Number totalOrderedQty = (Number) row[2];
            Number totalSkuCount = (Number) row[3];
            LocalDateTime createdAt = (LocalDateTime) row[4];
            String createdByName = (String) row[5];
            SalesOrder.SoStatus status = (SalesOrder.SoStatus) row[6];

            return SOTaskPoolDTO.builder()
                    .code(code)
                    .partnerName(partnerName)
                    .totalOrderedQty(totalOrderedQty != null ? totalOrderedQty.intValue() : 0)
                    .totalSkuCount(totalSkuCount != null ? totalSkuCount.intValue() : 0)
                    .createdAt(createdAt)
                    .createdByName(createdByName)
                    .status(status.name())
                    .build();
        }).toList();
    }

    @Transactional(readOnly = true)
    public SODetail getSODetail(String soCode) {
        SalesOrder so = soRepo.findByCodeWithDetails(soCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng: " + soCode));

        List<SalesOrderItem> items = soItemRepository.findBySOCodeWithFullSku(soCode);

        List<SODetail.Item> itemDTOs = items.stream().map(i -> SODetail.Item.builder()
                .soItemId(i.getId())
                .skuId(i.getSku().getId())
                .skuCode(i.getSku().getCode())
                .productName(i.getSku().getProduct() != null ? i.getSku().getProduct().getName() : "N/A")
                .sizeName(i.getSku().getSize() != null ? i.getSku().getSize().getName() : "N/A")
                .colorName(i.getSku().getColor() != null ? i.getSku().getColor().getName() : "N/A")
                .orderedQty(i.getOrderedQty())
                .pickedQty(i.getPickedQty())
                .price(i.getPrice())
                .note(i.getNote())
                .storageZoneName(
                        i.getSku().getStorageZone() != null ? i.getSku().getStorageZone().getName() : "Chưa cấu hình")
                .skuActive(i.getSku().isActive())
                .build()).toList();

        int totalOrderedQty = items.stream().mapToInt(SalesOrderItem::getOrderedQty).sum();
        int totalPickedQty = items.stream().mapToInt(SalesOrderItem::getPickedQty).sum();
        String pickedBy = so.getPickedBy() != null
                ? so.getPickedBy().getFullName() + "(" + so.getPickedBy().getEmail() + ")"
                : null;

        String createdBy = so.getCreatedBy() != null
                ? so.getCreatedBy().getFullName() + "(" + so.getCreatedBy().getEmail() + ")"
                : null;

        return SODetail.builder()
                .code(so.getCode())
                .partnerName(so.getPartner().getName())
                .partnerCode(so.getPartner().getCode())
                .createdDate(so.getCreatedAt())
                .createdBy(createdBy)
                .pickedByEmail(pickedBy)
                .status(so.getStatus().name())
                .rejectReason(so.getCancelReason())
                .totalOrderedQty(totalOrderedQty)
                .totalPickedQty(totalPickedQty)
                .items(itemDTOs)
                .build();
    }

    @Transactional
    public SODetail openPickingForm(String soCode, String username) {
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));

        SalesOrder so = soRepo.findByCodeWithDetails(soCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng: " + soCode));

        if (so.getPickedBy() == null || so.getPickedBy().getId() != user.getId()) {
            throw new IllegalStateException("Đơn hàng này không được gán cho bạn!");
        }

        if (so.getStatus() != SalesOrder.SoStatus.PICKING && so.getStatus() != SalesOrder.SoStatus.PICKED) {
            throw new IllegalStateException("Đơn hàng không ở trạng thái sẵn sàng xuất kho!");
        }

        List<SalesOrderItem> items = soItemRepository.findBySOCodeWithFullSku(soCode);

        List<SODetail.Item> itemDTOs = items.stream().map(i -> SODetail.Item.builder()
                .soItemId(i.getId())
                .skuCode(i.getSku().getCode())
                .productName(i.getSku().getProduct() != null ? i.getSku().getProduct().getName() : "N/A")
                .sizeName(i.getSku().getSize() != null ? i.getSku().getSize().getName() : "N/A")
                .colorName(i.getSku().getColor() != null ? i.getSku().getColor().getName() : "N/A")
                .orderedQty(i.getOrderedQty())
                .pickedQty(i.getPickedQty())
                .storageZoneName(
                        i.getSku().getStorageZone() != null ? i.getSku().getStorageZone().getName() : "Chưa cấu hình")
                .skuActive(i.getSku().isActive())
                .build()).sorted((a, b) -> {
                    String zoneA = a.getStorageZoneName();
                    String zoneB = b.getStorageZoneName();
                    boolean isAUnassigned = "Chưa cấu hình".equals(zoneA);
                    boolean isBUnassigned = "Chưa cấu hình".equals(zoneB);
                    if (isAUnassigned && !isBUnassigned)
                        return 1;
                    if (!isAUnassigned && isBUnassigned)
                        return -1;
                    if (isAUnassigned && isBUnassigned)
                        return 0;
                    return zoneA.compareToIgnoreCase(zoneB);
                }).toList();

        int totalOrderedQty = items.stream().mapToInt(SalesOrderItem::getOrderedQty).sum();

        return SODetail.builder()
                .code(so.getCode())
                .partnerName(so.getPartner().getName())
                .totalOrderedQty(totalOrderedQty)
                .createdDate(so.getCreatedAt())
                .status(so.getStatus().name())
                .pickedByEmail(so.getPickedBy() != null ? so.getPickedBy().getEmail() : null)
                .items(itemDTOs)
                .build();
    }

    @Transactional
    public void completeSOPicking(SOPickingForm form, String username) {
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        SalesOrder so = soRepo.findByCodeWithDetails(form.getSoCode())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn: " + form.getSoCode()));

        if (so.getPickedBy() == null || so.getPickedBy().getId() != user.getId()) {
            throw new IllegalStateException("Đơn không được gán cho bạn");
        }

        if (so.getStatus() != SalesOrder.SoStatus.PICKING) {
            throw new IllegalStateException("Đơn không ở trạng thái PICKING");
        }

        List<SalesOrderItem> dbItems = soItemRepository.findBySOCodeWithFullSku(so.getCode());
        Map<String, SalesOrderItem> dbItemMap = dbItems.stream()
                .collect(Collectors.toMap(i -> i.getSku().getCode(), i -> i));

        for (SOPickingForm.PickingItem formItem : form.getItems()) {
            SalesOrderItem dbItem = dbItemMap.get(formItem.getSkuCode());
            if (dbItem == null)
                throw new IllegalArgumentException("SKU không tồn tại trong đơn: " + formItem.getSkuCode());

            int pickedQty = formItem.getPickedQty();
            if (pickedQty < 0)
                throw new IllegalArgumentException("Số lượng không được âm");
            if (pickedQty > dbItem.getOrderedQty())
                throw new IllegalArgumentException("Không được bốc nhiều hơn số lượng đặt");

            // Kiểm tra tồn kho của SKU
            Sku sku = dbItem.getSku();
            if (sku.getStockQuantity() - pickedQty < 0) {
                throw new IllegalArgumentException("Tồn kho hiện tại của SKU " + sku.getCode() 
                        + " không đủ để bốc (Hiện tại: " + sku.getStockQuantity() + ", Yêu cầu: " + pickedQty + ")!");
            }

            if (pickedQty < dbItem.getOrderedQty()) {
                if (formItem.getNote() == null || formItem.getNote().trim().isEmpty()) {
                    throw new IllegalArgumentException("Vui lòng nhập lý do (Ghi chú) cho sản phẩm bốc thiếu (SKU: "
                            + dbItem.getSku().getCode() + ")");
                }
            }

            dbItem.setPickedQty(pickedQty);
            if (formItem.getNote() != null && !formItem.getNote().trim().isEmpty()) {
                dbItem.setNote(formItem.getNote().trim());
            }

            soItemRepository.save(dbItem);
        }

        so.setStatus(SalesOrder.SoStatus.PICKED);
        soRepo.save(so);
    }

    @Transactional
    public void confirmSOCompleted(String soCode, String username) {
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        SalesOrder so = soRepo.findByCodeWithDetails(soCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn: " + soCode));

        if (so.getPickedBy() == null || so.getPickedBy().getId() != user.getId()) {
            throw new IllegalStateException("Đơn không được gán cho bạn");
        }

        if (so.getStatus() != SalesOrder.SoStatus.PICKED) {
            throw new IllegalStateException("Đơn không ở trạng thái PICKED");
        }

        List<SalesOrderItem> dbItems = soItemRepository.findBySOCodeWithFullSku(so.getCode());

        for (SalesOrderItem dbItem : dbItems) {
            Sku sku = dbItem.getSku();
            int stockBefore = sku.getStockQuantity();
            int stockAfter = stockBefore - dbItem.getPickedQty();

            if (stockAfter < 0) {
                throw new IllegalStateException("Tồn kho của SKU " + sku.getCode() + " không đủ để xuất!");
            }

            sku.setStockQuantity(stockAfter);
            skuRepository.save(sku);

            inventoryLogRepository.save(InventoryLog.builder()
                    .sku(sku)
                    .adjustSrc(InventoryLog.AdjustSrc.SO)
                    .changeType(InventoryLog.ChangeType.DECREASE)
                    .stockBefore(stockBefore)
                    .stockAfter(stockAfter)
                    .referenceCode(soCode)
                    .performedBy(user)
                    .build());
        }

        so.setStatus(SalesOrder.SoStatus.COMPLETED);
        soRepo.save(so);
    }

    public Page<SalesOrder> getSOByCreatedByIdPaged(int id, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        return soRepo.findAllByCreatedByIdPaged(id, pageable);
    }

    public Page<SalesOrder> getSOFilteredWithCreatedById(String searchQuery, String statusFilter, LocalDate startDate, LocalDate endDate, int id, int page,
            int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        SalesOrder.SoStatus status = null;
        if (statusFilter != null && !statusFilter.trim().isEmpty()) {
            status = SalesOrder.SoStatus.valueOf(statusFilter.trim());
        }

        LocalDateTime startDateTime = (startDate != null) ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = (endDate != null) ? endDate.atTime(LocalTime.MAX) : null;

        return soRepo.findByFiltersAndCreatedById(searchQuery, status, startDateTime, endDateTime, id, pageable);
    }

    @Transactional
    public void approveSO(String soCode, Integer staffId) {
        SalesOrder so = soRepo.findByCode(soCode).orElseThrow();
        so.setStatus(SalesOrder.SoStatus.APPROVED);

        if (staffId != null) {
            User staff = userRepository.findById(staffId).orElseThrow();
            so.setPickedBy(staff);
        }

        soRepo.save(so);
    }

    @Transactional
    public void rejectSO(String soCode, String rejectReason) {
        SalesOrder so = soRepo.findByCode(soCode).orElseThrow();
        so.setStatus(SalesOrder.SoStatus.REJECTED);
        so.setCancelReason(rejectReason);
        soRepo.save(so);
    }

    @Transactional(readOnly = true)
    public List<SOTaskPoolDTO> getUnclaimedApprovedSOs() {
        // Lấy danh sách SO chờ nhận (status APPROVED và chưa gán cho ai)
        List<Object[]> results = soRepo.findApprovedSOsWithStats(
                null,
                List.of(SalesOrder.SoStatus.APPROVED));

        return results.stream().map(row -> {
            String code = (String) row[0];
            String partnerName = (String) row[1];
            Number totalOrderedQty = (Number) row[2];
            Number totalSkuCount = (Number) row[3];
            LocalDateTime createdAt = (LocalDateTime) row[4];
            String createdByName = (String) row[5];
            SalesOrder.SoStatus status = (SalesOrder.SoStatus) row[6];

            return SOTaskPoolDTO.builder()
                    .code(code)
                    .partnerName(partnerName)
                    .totalOrderedQty(totalOrderedQty != null ? totalOrderedQty.intValue() : 0)
                    .totalSkuCount(totalSkuCount != null ? totalSkuCount.intValue() : 0)
                    .createdAt(createdAt)
                    .createdByName(createdByName)
                    .status(status.name())
                    .build();
        }).toList();
    }

    @Transactional
    public void claimSO(String soCode, String username) {
        User staff = userRepository.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));

        SalesOrder so = soRepo.findByCode(soCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng: " + soCode));

        if (so.getStatus() != SalesOrder.SoStatus.APPROVED) {
            throw new IllegalStateException("Đơn hàng không ở trạng thái chờ nhận bốc hàng!");
        }

        if (so.getPickedBy() != null) {
            throw new IllegalStateException("Đơn hàng này đã được nhân viên khác nhận rồi!");
        }

        so.setPickedBy(staff);
        so.setStatus(SalesOrder.SoStatus.PICKING); // Chuyển sang trạng thái PICKING ngay khi nhận việc!
        soRepo.save(so);
    }

    public Page<SalesOrder> getSOByPickedByIdPaged(int id, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        return soRepo.findAllByPickedByIdPaged(id, pageable);
    }

    public Page<SalesOrder> getSOFilteredWithPickedById(String searchQuery, String statusFilter, LocalDate startDate, LocalDate endDate, int id, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        SalesOrder.SoStatus status = null;
        if (statusFilter != null && !statusFilter.trim().isEmpty()) {
            status = SalesOrder.SoStatus.valueOf(statusFilter.trim());
        }

        LocalDateTime startDateTime = (startDate != null) ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = (endDate != null) ? endDate.atTime(LocalTime.MAX) : null;

        return soRepo.findByFiltersAndPickedById(searchQuery, status, startDateTime, endDateTime, id, pageable);
    }

    public void saveSO(SalesOrder so, List<SalesOrderItem> items) {
        SalesOrder savedSo = soRepo.save(so);

        for (SalesOrderItem item : items) {
            item.setSalesOrder(savedSo);

            item.setPickedQty(0);

            soItemRepo.save(item);
        }
    }

    public SalesOrder getSOByCode(String soCode) {
        return soRepo.findByCode(soCode).orElseThrow();
    }

    public void cancelSO(String soCode) {
        SalesOrder so = soRepo.findByCode(soCode).orElseThrow();
        so.setStatus(SalesOrder.SoStatus.CANCELED);
        soRepo.save(so);
    }
}
