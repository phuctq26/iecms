package com.iecms.service;

import com.iecms.dto.PODetail;
import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.PurchaseOrderItem;
import com.iecms.entity.User;
import com.iecms.repository.POItemRepository;
import com.iecms.repository.PORepository;
import com.iecms.repository.SkuSupplierRepository;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class POService {
    private final PORepository poRepo;
    private final POItemRepository poItemRepo;
    private final UserRepository userRepo;
    private final SkuSupplierRepository skuSupplierRepo;

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public Page<PurchaseOrder> getPurchaseOrdersPaged(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return poRepo.findAllPaged(pageable);
    }

    public Page<PurchaseOrder> getPurchaseOrdersFiltered(String query, String statusStr, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        PurchaseOrder.PoStatus status = null;
        if (statusStr != null && !statusStr.trim().isEmpty()) {
            status = PurchaseOrder.PoStatus.valueOf(statusStr.trim());
        }

        return poRepo.findByFilters(query, status, pageable);
    }

    public void approvePO(String code, int staffId) {
        PurchaseOrder po = poRepo.findByCode(code).orElseThrow();
        User staff = userRepo.findById(staffId).orElseThrow();

        po.setStatus(PurchaseOrder.PoStatus.APPROVED);
        po.setReceivedBy(staff);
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
        PurchaseOrder po = poRepo.findByCode(code).orElseThrow();

        List<PurchaseOrderItem> items = poItemRepo.getItemsByPoCode(code);

        var totalExpectedQty = items.stream().mapToInt(PurchaseOrderItem::getExpectedQty).sum();
        var totalAcceptedQty = items.stream().mapToInt(PurchaseOrderItem::getAcceptedQty).sum();
        var totalDefectiveQty = items.stream().mapToInt(PurchaseOrderItem::getDefectiveQty).sum();

        List<PODetail.Item> itemDTOs = items.stream().map(i ->
                PODetail.Item.builder()
                        .productName(i.getSku().getProduct().getName())
                        .skuCode(i.getSku().getCode())
                        .expectedQty(i.getExpectedQty())
                        .acceptedQty(i.getAcceptedQty())
                        .defectiveQty(i.getDefectiveQty())
                        .price(i.getPrice())
                        .note(i.getNote())
                        .build()
                ).toList();

        return PODetail.builder()
                .code(po.getCode())
                .supplierName(po.getSupplier().getName())
                .supplierCode(po.getSupplier().getCode())
                .createdAt(po.getCreatedAt().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")))
                .createdBy(po.getCreatedBy().getEmail())
                .receivedBy(po.getReceivedBy() != null ? po.getReceivedBy().getEmail() : "N/A")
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
}