package com.iecms.controller.manager;

import com.iecms.entity.Notification;
import com.iecms.entity.Sku;
import com.iecms.entity.User;
import com.iecms.repository.NotificationRepository;
import com.iecms.repository.SkuRepository;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/api/manager/notifications")
@RequiredArgsConstructor
public class NotificationApiController {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SkuRepository skuRepository;
    private final com.iecms.service.NotificationService notificationService;

    @PostMapping("/request-replenishment")
    @ResponseBody
    public ResponseEntity<?> requestReplenishment(@RequestBody Map<String, Integer> payload) {
        Integer skuId = payload.get("skuId");
        if (skuId == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Thiếu thông tin skuId"));
        }

        Sku sku = skuRepository.findByIdWithRelations(skuId).orElse(null);
        if (sku == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Không tìm thấy SKU"));
        }

        // Gửi thông báo cho toàn bộ Điều phối viên (Coordinator)
        notificationService.sendNotificationToRole(
                "Coordinator",
                Notification.NotificationEventType.REPLENISHMENT_REQUEST,
                "Yêu cầu bổ sung hàng gấp",
                "Sản phẩm " + sku.getProduct().getName() + " (SKU: " + sku.getCode() + ") đang ở mức tồn kho chạm đáy ("
                        + sku.getStockQuantity() + "/" + sku.getMinimumThreshold() + "). Cần nhập bổ sung gấp!",
                "/coordinator/purchase-orders/create?skuCode=" + sku.getCode());

        return ResponseEntity.ok(Map.of("message", "Đã gửi yêu cầu nhập hàng tới Điều phối viên (BC) thành công!"));
    }
}
