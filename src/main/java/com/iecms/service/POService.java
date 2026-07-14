package com.iecms.service;

import com.iecms.dto.PODetail;
import com.iecms.dto.POReceivingForm;
import com.iecms.dto.POTaskPoolDTO;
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
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class POService {
    private final PORepository poRepo;
    private final POItemRepository poItemRepo;
    private final UserRepository userRepo;
    private final SkuRepository skuRepo;
    private final InventoryLogRepository inventoryLogRepository;
    private final SkuSupplierRepository skuSupplierRepo;
    private final PoLogRepository poLogRepo;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public Page<PurchaseOrder> getPurchaseOrdersPaged(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return poRepo.findAllPaged(pageable);
    }

    public Page<PurchaseOrder> getPOByCreatedByIdPaged(int userId, int page, int size){
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return poRepo.findAllByCreatedByIdPaged(userId, pageable);
    }

    public Page<PurchaseOrder> getPOByReceivedByIdPaged(int userId, int page, int size){
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return poRepo.findAllByReceivedByIdPaged(userId, pageable);
    }

    public Page<PurchaseOrder> getPurchaseOrdersFiltered(String query, String statusStr, LocalDate startDate, LocalDate endDate, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        PurchaseOrder.PoStatus status = null;
        if (statusStr != null && !statusStr.trim().isEmpty()) {
            status = PurchaseOrder.PoStatus.valueOf(statusStr.trim());
        }

        LocalDateTime startDateTime = (startDate != null) ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = (endDate != null) ? endDate.atTime(LocalTime.MAX) : null;

        return poRepo.findByFilters(query, status, startDateTime, endDateTime, pageable);
    }

    public Page<PurchaseOrder> getPOFilteredWithCreatedById(String query, String statusStr, LocalDate startDate, LocalDate endDate, int userId, int page, int size){
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        PurchaseOrder.PoStatus status = null;
        if (statusStr != null && !statusStr.trim().isEmpty()) {
            status = PurchaseOrder.PoStatus.valueOf(statusStr.trim());
        }

        LocalDateTime startDateTime = (startDate != null) ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = (endDate != null) ? endDate.atTime(LocalTime.MAX) : null;

        return poRepo.findByFiltersAndCreatedById(query, status, startDateTime, endDateTime, userId, pageable);
    }

    public void approvePO(String code, Integer staffId) {
        PurchaseOrder po = poRepo.findByCode(code).orElseThrow();
        po.setStatus(PurchaseOrder.PoStatus.APPROVED);

        if (staffId != null) {
            User staff = userRepo.findById(staffId).orElseThrow();
            po.setReceivedBy(staff);
        }

        poRepo.save(po);
    }

    public void rejectPO(String code, String reason) {
        PurchaseOrder po = poRepo.findByCode(code).orElseThrow();
        po.setStatus(PurchaseOrder.PoStatus.REJECTED);
        po.setRejectReason(reason);
        poRepo.save(po);
    }

    @Transactional(readOnly = true)
    public PODetail getPurchaseOrderDetail(String code) {
        PurchaseOrder po = poRepo.findByCode(code)
                .orElseThrow(() -> new IllegalArgumentException(" (Lý do: Mã PO không tồn tại trong hệ thống)"));

        List<PurchaseOrderItem> items = poItemRepo.getItemsByPoCode(code);

        var totalExpectedQty = items.stream().mapToInt(PurchaseOrderItem::getExpectedQty).sum();
        var totalAcceptedQty = items.stream().mapToInt(PurchaseOrderItem::getAcceptedQty).sum();
        var totalDefectiveQty = items.stream().mapToInt(PurchaseOrderItem::getDefectiveQty).sum();

        List<PODetail.Item> itemDTOs = items.stream().map(i -> {
            Sku sku = i.getSku();
            return PODetail.Item.builder()
                    .productName(i.getSku().getProduct().getName())
                    .skuId(i.getSku().getId())
                    .skuCode(i.getSku().getCode())
                    .colorName(sku.getColor() != null ? sku.getColor().getName() : "N/A")
                    .sizeName(sku.getSize() != null ? sku.getSize().getName() : "N/A")
                    .storageZoneName(sku.getStorageZone() != null ? sku.getStorageZone().getName() : "Chưa cấu hình")
                    .expectedQty(i.getExpectedQty())
                    .acceptedQty(i.getAcceptedQty())
                    .defectiveQty(i.getDefectiveQty())
                    .price(i.getPrice())
                    .note(i.getNote())
                    .build();
        }).toList();
        String receivedBy = po.getReceivedBy() != null
                ? po.getReceivedBy().getFullName() + "(" + po.getReceivedBy().getEmail() + ")"
                : null;
        String createdBy = po.getCreatedBy() != null
                ? po.getCreatedBy().getFullName() + "\n(" + po.getCreatedBy().getEmail() + ")"
                : null;
        return PODetail.builder()
                .code(po.getCode())
                .supplierName(po.getSupplier().getName())
                .supplierCode(po.getSupplier().getCode())
                .createdAt(po.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")))
                .createdBy(createdBy)
                .receivedBy(receivedBy)
                .status(po.getStatus().name())
                .rejectReason(po.getRejectReason())
                .totalExpectedQty(totalExpectedQty)
                .totalAcceptedQty(totalAcceptedQty)
                .totalDefectiveQty(totalDefectiveQty)
                .items(itemDTOs)
                .build();
    }

    @Transactional
    public void savePO(PurchaseOrder po, List<PurchaseOrderItem> items) {
        PurchaseOrder savedPo = poRepo.save(po);

        for (PurchaseOrderItem item : items) {
            item.setPurchaseOrder(savedPo);

            item.setAcceptedQty(0);
            item.setDefectiveQty(0);

            skuSupplierRepo.saveIfNotExist(item.getSku().getId(), po.getSupplier().getId());
            poItemRepo.save(item);
        }
    }

    @Transactional
    public PODetail openReceivingForm(String poCode, String username) {
        // Tải thông tin User và PO từ database
        User user = userRepo.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));
        PurchaseOrder po = poRepo.findByCodeWithSupplierAndReceiver(poCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng: " + poCode));

        // 1. Kiểm tra nếu PO chưa được gán cho ai HOẶC ID của người được gán khác ID của User đang đăng nhập
        if (po.getReceivedBy() == null || po.getReceivedBy().getId() != user.getId()) {
            throw new IllegalStateException("Đơn hàng này không được gán cho bạn!");
        }

        // 2. Kiểm tra nếu trạng thái PO khác RECEIVING
        if (!PurchaseOrder.PoStatus.RECEIVING.equals(po.getStatus())) {
            throw new IllegalStateException("Đơn hàng không ở trạng thái sẵn sàng tiếp nhận!");
        }

        // 3. Nếu trạng thái PO đang là APPROVED, hãy đổi sang trạng thái RECEIVING và
        // lưu lại
        if (PurchaseOrder.PoStatus.APPROVED.equals(po.getStatus())) {
            po.setStatus(PurchaseOrder.PoStatus.RECEIVING);
            poRepo.save(po);
            poLogRepo.save(PoLog.builder()
                    .purchaseOrder(po)
                    .performBy(user)
                    .statusFrom(PurchaseOrder.PoStatus.APPROVED)
                    .statusTo(PurchaseOrder.PoStatus.RECEIVING)
                    .reason("Nhân viên bắt đầu tiếp nhận kiểm đếm hàng")
                    .build());
        }

        // 4. Lấy danh sách sản phẩm của PO kèm thông tin SKU đầy đủ
        List<PurchaseOrderItem> items = poItemRepo.getItemsByPoCodeWithFullSku(poCode);

        // 5. Ánh xạ danh sách Entity sang danh sách DTO để hiển thị lên View
        List<PODetail.Item> itemDTOs = items.stream().map(i -> {
            Sku sku = i.getSku();
            return PODetail.Item.builder()
                    .productName(sku.getProduct() != null ? sku.getProduct().getName() : "N/A")
                    .skuId(sku.getId())
                    .skuCode(sku.getCode())
                    .colorName(sku.getColor() != null ? sku.getColor().getName() : "N/A")
                    .sizeName(sku.getSize() != null ? sku.getSize().getName() : "N/A")
                    .storageZoneName(sku.getStorageZone() != null ? sku.getStorageZone().getName() : "N/A")
                    .expectedQty(i.getExpectedQty())
                    .acceptedQty(i.getAcceptedQty())
                    .defectiveQty(i.getDefectiveQty())
                    .price(i.getPrice())
                    .note(i.getNote())
                    .build();
        }).sorted((a, b) -> {
            String zoneA = a.getStorageZoneName();
            String zoneB = b.getStorageZoneName();
            boolean isAUnassigned = "N/A".equals(zoneA);
            boolean isBUnassigned = "N/A".equals(zoneB);
            if (isAUnassigned && !isBUnassigned)
                return 1;
            if (!isAUnassigned && isBUnassigned)
                return -1;
            if (isAUnassigned && isBUnassigned)
                return 0;
            return zoneA.compareToIgnoreCase(zoneB);
        }).toList();

        int totalExpectedQty = items.stream().mapToInt(PurchaseOrderItem::getExpectedQty).sum();
        int totalAcceptedQty = items.stream().mapToInt(PurchaseOrderItem::getAcceptedQty).sum();
        int totalDefectiveQty = items.stream().mapToInt(PurchaseOrderItem::getDefectiveQty).sum();

        return PODetail.builder()
                .code(po.getCode())
                .supplierName(po.getSupplier().getName())
                .supplierCode(po.getSupplier().getCode())
                .createdAt(po.getCreatedAt().format(DATE_FORMATTER))
                .createdBy(po.getCreatedBy() != null ? po.getCreatedBy().getEmail() : "N/A")
                .receivedBy(po.getReceivedBy() != null ? po.getReceivedBy().getEmail() : null)
                .status(po.getStatus().name())
                .rejectReason(po.getRejectReason())
                .totalExpectedQty(totalExpectedQty)
                .totalAcceptedQty(totalAcceptedQty)
                .totalDefectiveQty(totalDefectiveQty)
                .items(itemDTOs)
                .build();
    }

    @Transactional
    public PODetail completePOReceiving(POReceivingForm form, String username) {
        User user = userRepo.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy tài khoản" + username));
        PurchaseOrder po = poRepo.findByCodeWithSupplierAndReceiver(form.getPoCode())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng: " + form.getPoCode()));

        // 1. Phân quyền và kiểm tra trạng thái
        if (po.getReceivedBy() == null || po.getReceivedBy().getId() != user.getId()) {
            throw new IllegalStateException("Đơn hàng này không được gán cho bạn!");
        }
        if (po.getStatus() != PurchaseOrder.PoStatus.APPROVED && po.getStatus() != PurchaseOrder.PoStatus.RECEIVING) {
            throw new IllegalStateException("Đơn hàng không ở trạng thái sẵn sàng tiếp nhận!");
        }
        if (form.getItems() == null || form.getItems().isEmpty()) {
            throw new IllegalArgumentException("Danh sách sản phẩm tiếp nhận không được trống!");
        }

        List<PurchaseOrderItem> dbItems = poItemRepo.getItemsByPoCodeWithFullSku(po.getCode());
        Map<String, PurchaseOrderItem> dbItemMap = dbItems.stream()
                .collect(Collectors.toMap(i -> i.getSku().getCode(), i -> i));

        // Duyệt qua từng sản phẩm từ form gửi lên
        for (POReceivingForm.ReceivingItem formItem : form.getItems()) {
            PurchaseOrderItem dbItem = dbItemMap.get(formItem.getSkuCode());
            if (dbItem == null) {
                throw new IllegalArgumentException("Sản phẩm không thuộc đơn hàng: " + formItem.getSkuCode());
            }

            int acceptedQty = formItem.getActualQty();
            int defectiveQty = formItem.getDefectiveQty();
            int totalReceived = acceptedQty + defectiveQty;

            // 1. Validate số lượng thực nhận không âm
            if (acceptedQty < 0) {
                throw new IllegalArgumentException(
                        "Mã " + formItem.getSkuCode() + ": Số lượng thực nhận không được nhỏ hơn 0!");
            }

            // 2. Validate số lượng hàng lỗi không âm
            if (defectiveQty < 0) {
                throw new IllegalArgumentException(
                        "Mã " + formItem.getSkuCode() + ": Số lượng hàng lỗi không được nhỏ hơn 0!");
            }

            // 3. Validate tổng số lượng thực nhận và lỗi không vượt quá số lượng đặt
            if (totalReceived > dbItem.getExpectedQty()) {
                throw new IllegalArgumentException("Mã " + formItem.getSkuCode()
                        + ": Tổng số lượng thực nhận và hàng lỗi ("
                        + totalReceived + ") không được vượt quá số lượng đặt hàng (" + dbItem.getExpectedQty() + ")!");
            }

            // 4. Validate khi cả hai bằng 0 thì phải có ghi chú lý do
            if (acceptedQty == 0 && defectiveQty == 0
                    && (formItem.getNote() == null || formItem.getNote().trim().isEmpty())) {
                throw new IllegalArgumentException("Mã " + formItem.getSkuCode()
                        + ": Khi số lượng nhận và lỗi đều là 0, vui lòng nhập ghi chú lý do!");
            }

            // Cập nhật số lượng kiểm đếm vào POItem
            dbItem.setAcceptedQty(acceptedQty);
            dbItem.setDefectiveQty(defectiveQty);
            dbItem.setNote(formItem.getNote());
            poItemRepo.save(dbItem);

            // 4. Cập nhật tồn kho SKU (Optimistic Lock)
            Sku sku = dbItem.getSku();
            int stockBefore = sku.getStockQuantity();

            int stockAfter = stockBefore + acceptedQty;
            sku.setStockQuantity(stockAfter);
            skuRepo.save(sku); // Kích hoạt @Version

            // Test Locking
            if ("Test-Lock-1".equals(po.getCode())) {
                try {
                    Thread.sleep(5000); // Sleep 5 seconds to give user time to submit

                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }

            // 5. Ghi log thay đổi kho và trạng thai
            inventoryLogRepository.save(InventoryLog.builder()
                    .sku(sku)
                    .adjustSrc(InventoryLog.AdjustSrc.PO)
                    .changeType(InventoryLog.ChangeType.INCREASE)
                    .stockBefore(stockBefore)
                    .stockAfter(stockAfter)
                    .referenceCode(form.getPoCode())
                    .performedBy(user)
                    .build());
        }

        // 6. Cập nhật trạng thái đơn hàng PO sang Hoàn thành (COMPLETED)
        po.setStatus(PurchaseOrder.PoStatus.COMPLETED);
        poRepo.save(po);

        poLogRepo.save(PoLog.builder()
                .purchaseOrder(po)
                .performBy(user)
                .statusFrom(PurchaseOrder.PoStatus.RECEIVING)
                .statusTo(PurchaseOrder.PoStatus.COMPLETED)
                .reason("Nhân viên xác nhận hoàn thành nhập kho")
                .build());
        // 7. Gọi lại hàm có sẵn để trả về thông tin chi tiết PO dưới dạng PODetail
        return getPurchaseOrderDetail(po.getCode());
    }

    @Transactional(readOnly = true)
    public List<POTaskPoolDTO> getApprovedPOsForStaff(String username) {
        // 1. Tìm User đăng nhập theo email
        User user = userRepo.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));

        // 2. Gọi Repository lấy danh sách PO của riêng Staff này (chỉ lấy trạng thái RECEIVING)
        List<Object[]> rows = poRepo.findApprovedPOsWithStats(
                user.getId(),
                List.of(PurchaseOrder.PoStatus.RECEIVING));

        // 3. Map sang POTaskPoolDTO
        return rows.stream().map(row -> {
            String code = (String) row[0];
            String supplierName = (String) row[1];
            Number totalExpectedQty = (Number) row[2];
            Number totalSkuCount = (Number) row[3];
            LocalDateTime createdAt = (LocalDateTime) row[4];
            String createdByName = (String) row[5];
            PurchaseOrder.PoStatus status = (PurchaseOrder.PoStatus) row[6];

            return POTaskPoolDTO.builder()
                    .code(code)
                    .supplierName(supplierName)
                    .totalOrderedQty(totalExpectedQty != null ? totalExpectedQty.intValue() : 0)
                    .totalSkuCount(totalSkuCount != null ? totalSkuCount.intValue() : 0)
                    .createdAt(createdAt)
                    .createdByName(createdByName)
                    .status(status.name())
                    .build();
        }).toList();
    }

    // ──────────────────────────────────────────────
    // Task Pool
    // ──────────────────────────────────────────────

    @Transactional(readOnly = true)
    public List<POTaskPoolDTO> getUnclaimedApprovedPOs() {
        // Lấy danh sách PO chờ nhận (status APPROVED và chưa gán cho ai)
        List<Object[]> results = poRepo.findApprovedPOsWithStats(
                null,
                List.of(PurchaseOrder.PoStatus.APPROVED));

        // Map sang POTaskPoolDTO
        return results.stream().map(row -> {
            String code = (String) row[0];
            String supplierName = (String) row[1];
            Number totalExpectedQty = (Number) row[2];
            Number totalSkuCount = (Number) row[3];
            LocalDateTime createdAt = (LocalDateTime) row[4];
            String createdByName = (String) row[5];
            PurchaseOrder.PoStatus status = (PurchaseOrder.PoStatus) row[6];

            return POTaskPoolDTO.builder()
                    .code(code)
                    .supplierName(supplierName)
                    .totalOrderedQty(totalExpectedQty != null ? totalExpectedQty.intValue() : 0)
                    .totalSkuCount(totalSkuCount != null ? totalSkuCount.intValue() : 0)
                    .createdAt(createdAt)
                    .createdByName(createdByName)
                    .status(status.name())
                    .build();
        }).toList();
    }

    @Transactional
    public void claimPO(String poCode, String username) {
        User staff = userRepo.findByEmail(username)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + username));

        PurchaseOrder po = poRepo.findByCodeWithSupplierAndReceiver(poCode)
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy đơn hàng: " + poCode));

        // Kiểm tra trạng thái
        if (!PurchaseOrder.PoStatus.APPROVED.equals(po.getStatus())) {
            throw new IllegalStateException("Đơn hàng không còn ở trạng thái chờ nhận.");
        }

        // Kiểm tra race condition: đã có người nhận chưa
        if (po.getReceivedBy() != null) {
            throw new IllegalStateException("Đơn hàng này đã được nhân viên khác nhận rồi.");
        }

        po.setReceivedBy(staff);
        po.setStatus(PurchaseOrder.PoStatus.RECEIVING);
        poRepo.save(po);

        // Lưu log chuyển trạng thái
        poLogRepo.save(PoLog.builder()
                .purchaseOrder(po)
                .performBy(staff)
                .statusFrom(PurchaseOrder.PoStatus.APPROVED)
                .statusTo(PurchaseOrder.PoStatus.RECEIVING)
                .reason("Nhân viên nhận việc từ Task Pool, chuyển sang RECEIVING")
                .build());
    }

    public Page<PurchaseOrder> getPOFilteredWithReceivedById(String searchQuery, String statusFilter, LocalDate startDate, LocalDate endDate, int id, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        PurchaseOrder.PoStatus status = null;
        if (statusFilter != null && !statusFilter.trim().isEmpty()) {
            status = PurchaseOrder.PoStatus.valueOf(statusFilter.trim());
        }

        LocalDateTime startDateTime = (startDate != null) ? startDate.atStartOfDay() : null;
        LocalDateTime endDateTime = (endDate != null) ? endDate.atTime(LocalTime.MAX) : null;

        return poRepo.findByFiltersAndReceivedById(searchQuery, status, startDateTime, endDateTime, id, pageable);
    }

    public PurchaseOrder getPOByCode(String poCode) {
        return poRepo.findByCode(poCode).orElseThrow();
    }

    public void cancelPO(String poCode) {
        PurchaseOrder po = poRepo.findByCode(poCode).orElseThrow();
        po.setStatus(PurchaseOrder.PoStatus.CANCELED);
        poRepo.save(po);
    }
}