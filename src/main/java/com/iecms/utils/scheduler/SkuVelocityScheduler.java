package com.iecms.utils.scheduler;

import com.iecms.dto.SkuListDTO.VelocityLabel;
import com.iecms.entity.Sku;
import com.iecms.repository.SkuRepository;
import com.iecms.repository.InventoryLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Scheduled Job chạy định kỳ để cập nhật tốc độ bán (velocity_label).
 * Sử dụng thuật toán Tỷ lệ Sell-Through Rate (STR) 90 ngày (chuẩn Amazon IPI).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SkuVelocityScheduler {

    private final SkuRepository skuRepository;
    private final InventoryLogRepository inventoryLogRepository;

    private final double strFastThreshold= 3.0;
    private final double strSlowThreshold = 1.0;

    @Scheduled(cron = "0 0 0 * * *")
    @Transactional
    public void updateVelocityLabels() {
        log.info("[SkuVelocityScheduler] Bắt đầu cập nhật velocity_label theo thuật toán STR 90 ngày lúc {}", LocalDateTime.now());
        long start = System.currentTimeMillis();

        try {
            // 1. Lấy toàn bộ SKU active để thực hiện tính toán
            List<Sku> activeSkus = skuRepository.findAllActiveForVelocityUpdate();
            if (activeSkus.isEmpty()) {
                log.info("[SkuVelocityScheduler] Không tìm thấy SKU active nào.");
                return;
            }

            List<Sku> skusToUpdate = new ArrayList<>();
            LocalDateTime ninetyDaysAgo = LocalDateTime.now().minusDays(90);

            // 2. Tính toán STR và phân loại nhãn cho từng SKU
            for (Sku sku : activeSkus) {
                int skuId = sku.getId();
                int stockCurrent = sku.getStockQuantity();
                int stock30 = getStockAtDaysAgo(skuId, 30, stockCurrent);
                int stock60 = getStockAtDaysAgo(skuId, 60, stockCurrent);
                int stock90 = getStockAtDaysAgo(skuId, 90, stockCurrent);

                Long totalOutQtyNullable = inventoryLogRepository.findTotalOutQtyLast90Days(skuId, ninetyDaysAgo);
                long totalOutQty = (totalOutQtyNullable != null) ? totalOutQtyNullable : 0L;

                // Tồn kho trung bình (90 ngày) = (Tồn_hiện_tại + Tồn_30d + Tồn_60d + Tồn_90d) / 4.0
                double averageStock = (stockCurrent + stock30 + stock60 + stock90) / 4.0;

                // STR = Tổng số lượng xuất bán (90 ngày) / Tồn kho trung bình (90 ngày)
                double strValue;
                if (averageStock == 0.0) {
                    strValue = (totalOutQty > 0) ? Double.MAX_VALUE : 0.0;
                } else {
                    strValue = (double) totalOutQty / averageStock;
                }

                VelocityLabel newLabel;

                if (totalOutQty == 0) {
                    // Chưa có bất kỳ giao dịch xuất bán nào
                    newLabel = VelocityLabel.NOT_SOLD;
                } else {
                    // Có phát sinh xuất bán
                    if (strValue >= strFastThreshold) {
                        newLabel = VelocityLabel.FAST_MOVING;
                    } else if (strValue >= strSlowThreshold) {
                        newLabel = VelocityLabel.SLOW_MOVING;
                    } else {
                        // STR < 1.0
                        newLabel = VelocityLabel.NON_MOVING;
                    }
                }

                // Dirty checking
                if (newLabel != sku.getVelocityLabel()) {
                    sku.setVelocityLabel(newLabel);
                    skusToUpdate.add(sku);
                }
            }

            // 3. Lưu thay đổi
            if (!skusToUpdate.isEmpty()) {
                skuRepository.saveAll(skusToUpdate);
                log.info("[SkuVelocityScheduler] Đã cập nhật thành công nhãn của {}/{} SKU.", skusToUpdate.size(), activeSkus.size());
            } else {
                log.info("[SkuVelocityScheduler] Không có SKU nào cần thay đổi nhãn.");
            }

            long elapsed = System.currentTimeMillis() - start;
            log.info("[SkuVelocityScheduler] Hoàn tất cập nhật nhãn tốc độ bán trong {}ms", elapsed);

        } catch (Exception e) {
            log.error("[SkuVelocityScheduler] Lỗi nghiêm trọng khi cập nhật velocity_label: {}", e.getMessage(), e);
            throw e;
        }
    }

    /**
     * Tính lịch sử tồn kho
     * Phục vụ cho tính toán tồn kho trung bình.
     */
    private int getStockAtDaysAgo(int skuId, int daysAgo, int currentStock) {
        LocalDateTime targetDate = LocalDateTime.now().minusDays(daysAgo);
        
        // 1. Tìm log gần nhất tính đến thời điểm daysAgo
        Integer stockAfter = inventoryLogRepository.findStockAtDate(skuId, targetDate);
        if (stockAfter != null) {
            return stockAfter;
        }
        
        // 2. Fallback 1: Lấy stock_before của giao dịch đầu tiên của SKU
        Integer firstStockBefore = inventoryLogRepository.findFirstStockBefore(skuId);
        if (firstStockBefore != null) {
            return firstStockBefore;
        }
        
        // 3. Fallback 2: Trả về tồn kho hiện tại
        return currentStock;
    }
}
