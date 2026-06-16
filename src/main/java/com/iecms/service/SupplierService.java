package com.iecms.service;

import com.iecms.entity.Supplier;
import com.iecms.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SupplierService {
    private final SupplierRepository supplierRepo;

    public List<Supplier> getAllSuppliers() {
        return supplierRepo.findAllByIsActiveTrue();
    }

    public Supplier getSupplierById(int id) {
        return supplierRepo.findById(id).orElseThrow();
    }
}
