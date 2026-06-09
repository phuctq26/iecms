package com.iecms.service;

import com.iecms.entity.PurchaseOrder;
import com.iecms.repository.PORepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class POService {
    private final PORepository poRepo;


}
