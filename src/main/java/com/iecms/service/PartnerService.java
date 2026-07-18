package com.iecms.service;

import com.iecms.entity.Partner;
import com.iecms.entity.Supplier;
import com.iecms.repository.PartnerRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PartnerService {
    private final PartnerRepository partnerRepo;

    public List<Partner> getAllPartners() {
        return partnerRepo.findAllByIsActiveTrue();
    }

    public Partner getPartnerById(int id) {
        return partnerRepo.findById(id).orElseThrow();
    }
}
