package com.iecms.service;

import com.iecms.dto.PartnerSummaryDTO;
import com.iecms.entity.Partner;
import com.iecms.repository.PartnerRepository;
import com.iecms.repository.SORepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PartnerService {
    private final PartnerRepository partnerRepo;
    private final SORepository soRepo;

    public List<Partner> getAllPartners() {
        return partnerRepo.findAllByIsActiveTrue();
    }

    public Partner getPartnerById(int id) {
        return partnerRepo.findById(id).orElseThrow();
    }

    /**
     * Lấy danh sách đối tác đang hoạt động kèm thống kê:
     *  - completedSoCount : số SO đã hoàn thành
     *  - totalItemsSold   : tổng SL sản phẩm đã xuất thành công
     * Dùng 1 query GROUP BY thay vì N+1 queries.
     */
    public List<PartnerSummaryDTO> getAllPartnerSummaries() {
        List<Partner> partners = partnerRepo.findAllByIsActiveTrue();

        // Map [partnerId -> Object[]] từ kết quả query thống kê
        Map<Integer, Object[]> statsMap = soRepo.findCompletedStatsGroupedByPartner()
                .stream()
                .collect(Collectors.toMap(
                        row -> ((Number) row[0]).intValue(),
                        row -> row
                ));

        return partners.stream().map(p -> {
            Object[] stats = statsMap.get(p.getId());
            long completedSoCount = stats != null ? ((Number) stats[1]).longValue() : 0L;
            long totalItemsSold   = stats != null ? ((Number) stats[2]).longValue() : 0L;

            return PartnerSummaryDTO.builder()
                    .id(p.getId())
                    .code(p.getCode())
                    .name(p.getName())
                    .type(p.getType())
                    .contactName(p.getContactName())
                    .address(p.getAddress())
                    .active(p.isActive())
                    .completedSoCount(completedSoCount)
                    .totalItemsSold(totalItemsSold)
                    .build();
        }).toList();
    }
}
