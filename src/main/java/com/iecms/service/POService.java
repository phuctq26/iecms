package com.iecms.service;

import com.iecms.entity.PurchaseOrder;
import com.iecms.repository.PORepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class POService {
    private final PORepository poRepo;

    public List<PurchaseOrder> getAllPurchaseOrders() {
        return poRepo.findAllWithSupplierAndUser();
    }
}