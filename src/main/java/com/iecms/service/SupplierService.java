package com.iecms.service;

import com.iecms.dto.SupplierSummaryDTO;
import com.iecms.entity.Supplier;
import com.iecms.repository.PORepository;
import com.iecms.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SupplierService {
    private final SupplierRepository supplierRepo;
    private final PORepository poRepo;

    public List<Supplier> getAllSuppliers() {
        return supplierRepo.findAllByIsActiveTrue();
    }

    public Supplier getSupplierById(int id) {
        return supplierRepo.findById(id).orElseThrow();
    }

    public List<SupplierSummaryDTO> getAllSupplierSummaries() {
        List<Supplier> suppliers = supplierRepo.findAllByIsActiveTrue();

        List<Object[]> statsRows = poRepo.findCompletedStatsGroupedBySupplier();

        Map<Integer, Object[]> statsMap = statsRows.stream()
                .collect(Collectors.toMap(
                        row -> ((Number) row[0]).intValue(),
                        row -> row
                ));

        return suppliers.stream().map(s -> {
            Object[] stats = statsMap.get(s.getId());
            long completedCount  = stats != null ? ((Number) stats[1]).longValue() : 0L;
            long totalAccepted   = stats != null ? ((Number) stats[2]).longValue() : 0L;
            long totalDefective  = stats != null ? ((Number) stats[3]).longValue() : 0L;
            long total = totalAccepted + totalDefective;
            double defectRate = total > 0 ? (double) totalDefective / total * 100.0 : 0.0;

            return SupplierSummaryDTO.builder()
                    .id(s.getId())
                    .code(s.getCode())
                    .name(s.getName())
                    .active(s.isActive())
                    .completedPoCount(completedCount)
                    .defectRate(defectRate)
                    .build();
        }).toList();
    }
}
