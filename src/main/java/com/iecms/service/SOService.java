package com.iecms.service;

import com.iecms.entity.PurchaseOrder;
import com.iecms.entity.SalesOrder;
import com.iecms.repository.SORepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SOService {
    private final SORepository soRepo;

    public Page<SalesOrder> getAllSOPaged(int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        return soRepo.findAllPaged(pageable);
    }

    public Page<SalesOrder> getAllSOFiltered(String searchQuery, String statusFilter, int page, int pageSize) {
        Pageable pageable = PageRequest.of(page, pageSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        SalesOrder.SoStatus status = null;
        if (statusFilter != null && !statusFilter.trim().isEmpty()) {
            status = SalesOrder.SoStatus.valueOf(statusFilter.trim());
        }

        return soRepo.findByFilters(searchQuery, status, pageable);
    }
}
