package com.iecms.service;

import com.iecms.dto.SODetail;
import com.iecms.dto.SOPickingForm;
import com.iecms.dto.ShortPickForm;
import com.iecms.entity.*;
import com.iecms.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SOService {
    private final SORepository soRepo;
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
    public List<SODetail> getApprovedSOsForStaff(String username) {
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));

        List<SalesOrder> sos = soRepo.findByPickedByIdAndStatusIn(
                user.getId(),
                List.of(SalesOrder.SoStatus.APPROVED, SalesOrder.SoStatus.PICKING, SalesOrder.SoStatus.PICKED));

        return sos.stream().map(so -> {
            List<SalesOrderItem> items = soItemRepository.findBySOCodeWithFullSku(so.getCode());
            int totalOrderedQty = items.stream().mapToInt(SalesOrderItem::getOrderedQty).sum();

            return SODetail.builder()
                    .code(so.getCode())
                    .partnerName(so.getPartner().getName())
                    .totalOrderedQty(totalOrderedQty)
                    .createdDate(so.getCreatedAt())
                    .status(so.getStatus().name())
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

        return SODetail.builder()
                .code(so.getCode())
                .partnerName(so.getPartner().getName())
                .partnerCode(so.getPartner().getCode())
                .createdDate(so.getCreatedAt())
                .createdBy(so.getCreatedBy() != null ? so.getCreatedBy().getEmail() : "N/A")
                .pickedByEmail(so.getPickedBy() != null ? so.getPickedBy().getEmail() : "N/A")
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

        if (so.getStatus() != SalesOrder.SoStatus.APPROVED && so.getStatus() != SalesOrder.SoStatus.PICKING
                && so.getStatus() != SalesOrder.SoStatus.PICKED) {
            throw new IllegalStateException("Đơn hàng không ở trạng thái sẵn sàng xuất kho!");
        }

        if (so.getStatus() == SalesOrder.SoStatus.APPROVED) {
            so.setStatus(SalesOrder.SoStatus.PICKING);
            soRepo.save(so);
            // Log this somehow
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
                    if (!a.isSkuActive() && b.isSkuActive())
                        return 1;
                    if (a.isSkuActive() && !b.isSkuActive())
                        return -1;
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
                .pickedByEmail(so.getPickedBy() != null ? so.getPickedBy().getEmail() : "N/A")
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

    @Transactional
    public void reportShortPick(ShortPickForm form, String username) {
        User user = userRepository.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        SalesOrder so = soRepo.findByCodeWithDetails(form.getSoCode())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn: " + form.getSoCode()));

        if (so.getPickedBy() == null || so.getPickedBy().getId() != user.getId()) {
            throw new IllegalStateException("Đơn không được gán cho bạn");
        }

        if (so.getStatus() != SalesOrder.SoStatus.PICKING) {
            throw new IllegalStateException("Chỉ được báo lỗi khi đang ở trạng thái PICKING");
        }

        Sku sku = skuRepository.findByCode(form.getSkuCode())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy SKU"));

        SalesOrderItem dbItem = soItemRepository.findBySOCodeWithFullSku(so.getCode()).stream()
                .filter(i -> i.getSku().getCode().equals(form.getSkuCode()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Sản phẩm không thuộc đơn hàng"));

        sku.setActive(false);
        skuRepository.save(sku);

        // Tạo phiếu kiểm kê AD_HOC cho trường hợp báo thiếu hàng
        List<InventoryCheck> existingChecks = inventoryCheckRepository.findByReferenceSoCode(so.getCode());
        boolean hasPending = existingChecks.stream().anyMatch(c -> c.getStatus() == InventoryCheck.CheckStatus.PENDING);

        if (!hasPending) {
            // Tạo Header
            InventoryCheck check = InventoryCheck.builder()
                    .code("IC-SO-" + System.currentTimeMillis())
                    .type(InventoryCheck.CheckType.AD_HOC)
                    .createdBy(user)
                    .assignedStaff(user)
                    .status(InventoryCheck.CheckStatus.PENDING)
                    .notes("Reported Short Pick from SO: " + so.getCode() + ". Note: " + form.getNote())
                    .build();
            // Tạo Item cho SKU bị thiếu
            com.iecms.entity.InventoryItem item = com.iecms.entity.InventoryItem.builder()
                    .inventoryCheck(check)
                    .sku(sku)
                    .systemQty(sku.getStockQuantity())
                    .actualQty(form.getActualQty())
                    .defectiveQty(form.getDefectiveQty())
                    .isAdjusted(false)
                    .storageZone(sku.getStorageZone())
                    .category(sku.getProduct() != null ? sku.getProduct().getCategory() : null)
                    .build();
            check.setItems(java.util.List.of(item));
            inventoryCheckRepository.save(check);
        }

        // so.setShortPickSku(sku);
        // so.setStatus(SalesOrder.SoStatus.EXCEPTION);
        soRepo.save(so);

        notificationService.sendNotificationToRole(
                "Manager",
                Notification.NotificationEventType.SO_SHORT_PICK_EXCEPTION,
                "Báo cáo thiếu hàng - Cần xử lý",
                "Đơn xuất " + so.getCode() + " có SKU " + sku.getCode() + " bị thiếu hàng. Cần kiểm tra và quyết định.",
                "/manager/sale-orders/detail?soCode=" + so.getCode());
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

    @jakarta.annotation.PostConstruct
    @Transactional
    public void fixOldExceptionStatuses() {
        try {
            soRepo.fixExceptionStatuses();
        } catch (Exception e) {
            System.err.println("Failed to fix old EXCEPTION status records: " + e.getMessage());
        }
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
}
