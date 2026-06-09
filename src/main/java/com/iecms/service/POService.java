package com.iecms.service;

import com.iecms.entity.PurchaseOrder;
import com.iecms.repository.PORepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class POService {
    private final PORepository poRepo;

    public Page<PurchaseOrder> getPurchaseOrdersPaged(int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        return poRepo.findAllPaged(pageable);
    }

    public Page<PurchaseOrder> getPurchaseOrdersFiltered(String query, String statusStr, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        PurchaseOrder.PoStatus status = null;
        if (statusStr != null && !statusStr.trim().isEmpty()) {
            try {
                status = PurchaseOrder.PoStatus.valueOf(statusStr.trim());
            } catch (IllegalArgumentException e) {
                // Trạng thái không hợp lệ thì bỏ qua filter status
            }
        }

        return poRepo.findByFilters(query, status, pageable);
    }
}