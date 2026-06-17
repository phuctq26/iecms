package com.iecms.utils.scheduler;

import com.iecms.dto.SkuListDTO.VelocityLabel;
import com.iecms.entity.Sku;
import com.iecms.repository.InventoryLogRepository;
import com.iecms.repository.SkuRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/*
  Scheduled Job chạy hàng ngày để cập nhật tốc độ bán (velocity_label).
  Thuật toán phân loại kết hợp Đóng góp lũy kế (Pareto FSN) và Ngưỡng bảo vệ sản phẩm mới:
  NOT_SOLD - Thực sự chưa bán được cái nào (sold == 0) và hiện không còn hàng tồn.
  DEAD_STOCK - Hàng tồn đọng. Đã tạo > 30 ngày, có hàng tồn nhưng bán được cực ít hoặc nằm ở nhóm 5% cuối.
  FAST_MOVING - Nhóm đóng góp lũy kế 70% doanh số số lượng cao nhất và bán >= ngưỡng tối thiểu.
  SLOW_MOVING - Nhóm đóng góp lũy kế từ 70% - 95% tiếp theo hoặc hàng mới về chưa đủ data đánh giá.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SkuVelocityScheduler {

    private final SkuRepository skuRepository;
    private final InventoryLogRepository inventoryLogRepository;

    @Value("${velocity.cumulative.fast-threshold:70.0}")
    private double fastThreshold;

    @Value("${velocity.cumulative.slow-threshold:95.0}")
    private double slowThreshold;

    @Value("${velocity.min-qty-threshold:5}")
    private int minQtyThreshold;

    @Value("${velocity.grace-period-days:30}")
    private int gracePeriodDays;
    // cron = "0 25 1 * * *"

    @Scheduled(cron = "0 25 1 * * *")
    @Transactional
    public void updateVelocityLabels() {
        log.info("[SkuVelocityScheduler] Bắt đầu cập nhật velocity_label lúc {}", LocalDateTime.now());
        long start = System.currentTimeMillis();

        try {
            // 1. Lấy toàn bộ SKU active
            List<Sku> allSkus = skuRepository.findAllActiveForVelocityUpdate();
            if (allSkus.isEmpty()) {
                log.info("[SkuVelocityScheduler] Không có SKU active nào. Kết thúc.");
                return;
            }

            // 2. Lấy lượng bán trong 90 ngày của các SKU
            Map<Integer, Long> soldMap = inventoryLogRepository
                    .findSoldQtyForAllActiveSkusLast90Days()
                    .stream()
                    .collect(Collectors.toMap(
                            row -> (Integer) row[0],
                            row -> ((Number) row[1]).longValue()));

            // 3. Tính tổng lượng xuất kho của cả hệ thống
            long totalSoldAllWarehouse = soldMap.values().stream().mapToLong(Long::longValue).sum();
            log.info("[SkuVelocityScheduler] Tổng lượng xuất kho 90 ngày: {} sản phẩm", totalSoldAllWarehouse);

            // 4. Sắp xếp SKU theo lượng bán giảm dần
            List<Sku> sortedSkus = new ArrayList<>(allSkus);
            sortedSkus.sort((s1, s2) -> {
                long sold1 = soldMap.getOrDefault(s1.getId(), 0L);
                long sold2 = soldMap.getOrDefault(s2.getId(), 0L);
                return Long.compare(sold2, sold1); // Giảm dần
            });

            // 5. Tính lũy kế và gắn nhãn theo các quy tắc nghiệp vụ chuẩn hóa
            long runningSum = 0;
            int updatedCount = 0;
            LocalDateTime thresholdGracePeriod = LocalDateTime.now().minusDays(gracePeriodDays);

            for (Sku sku : sortedSkus) {
                long sold = soldMap.getOrDefault(sku.getId(), 0L);
                runningSum += sold;

                // Tính % tích lũy đóng góp lũy kế
                double cumulativePercent = totalSoldAllWarehouse > 0
                        ? (double) runningSum / totalSoldAllWarehouse * 100.0
                        : 100.0;

                VelocityLabel newLabel;

                // Quy tắc A: Thực sự chưa từng bán được sản phẩm nào (sold == 0)
                if (sold == 0) {
                    if (sku.getStockQuantity() == 0) {
                        newLabel = VelocityLabel.NOT_SOLD; // Chưa từng bán và cũng hết hàng
                    } else {
                        // Có hàng tồn kho nhưng chưa phát sinh đơn hàng
                        newLabel = sku.getCreatedAt().isBefore(thresholdGracePeriod)
                                ? VelocityLabel.DEAD_STOCK // Đã ở kho quá thời gian cho phép
                                : VelocityLabel.SLOW_MOVING; // Hàng mới nhập chưa lâu
                    }
                }
                // Quy tắc B: Đã bán nhưng lượng bán thấp hơn ngưỡng tối thiểu để đánh giá (sold
                // < minQtyThreshold)
                else if (sold < minQtyThreshold) {
                    if (sku.getCreatedAt().isAfter(thresholdGracePeriod)) {
                        newLabel = VelocityLabel.SLOW_MOVING; // Bảo vệ hàng mới, tránh gắn nhãn DEAD_STOCK
                    } else {
                        // Trên grace-period ngày mà bán được quá ít -> Gắn DEAD_STOCK bất kể tồn kho
                        newLabel = VelocityLabel.DEAD_STOCK;
                    }
                }
                // Quy tắc C: Có dữ liệu bán hàng đủ lớn -> Áp dụng phân tích Pareto lũy kế (%)
                else {
                    if (cumulativePercent <= fastThreshold) {
                        newLabel = VelocityLabel.FAST_MOVING;
                    } else if (cumulativePercent <= slowThreshold) {
                        newLabel = VelocityLabel.SLOW_MOVING;
                    } else {
                        // Thuộc nhóm đóng góp cực nhỏ (5% cuối cùng) -> Tách biệt hàng mới và hàng cũ
                        if (sku.getCreatedAt().isAfter(thresholdGracePeriod)) {
                            newLabel = VelocityLabel.SLOW_MOVING;
                        } else {
                            newLabel = VelocityLabel.DEAD_STOCK;
                        }
                    }
                }

                // Chỉ ghi đĩa nếu nhãn thực sự thay đổi giá trị
                if (newLabel != sku.getVelocityLabel()) {
                    sku.setVelocityLabel(newLabel);
                    updatedCount++;
                }
            }

            long elapsed = System.currentTimeMillis() - start;
            log.info("[SkuVelocityScheduler] Hoàn tất: Cập nhật thành công {}/{} SKU trong {}ms",
                    updatedCount, allSkus.size(), elapsed);

        } catch (Exception e) {
            log.error("[SkuVelocityScheduler] Lỗi nghiêm trọng khi cập nhật velocity_label: {}", e.getMessage(), e);
            throw e;
        }
    }
}
