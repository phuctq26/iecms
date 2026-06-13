package com.iecms.controller.manager;

import com.iecms.entity.Notification;
import com.iecms.entity.Sku;
import com.iecms.entity.User;
import com.iecms.repository.NotificationRepository;
import com.iecms.repository.SkuRepository;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/manager/notifications")
@RequiredArgsConstructor
public class NotificationApiController {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;
    private final SkuRepository skuRepository;

    @PostMapping("/request-replenishment")
    public ResponseEntity<?> requestReplenishment(@RequestBody Map<String, Integer> payload) {
        Integer skuId = payload.get("skuId");
        if (skuId == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Thiếu thông tin skuId"));
        }

        Sku sku = skuRepository.findByIdWithRelations(skuId).orElse(null);
        if (sku == null) {
            return ResponseEntity.badRequest().body(Map.of("message", "Không tìm thấy SKU"));
        }

        List<User> bcUsers = userRepository.findActiveUsersByRoleNameContaining("BC");
        if (bcUsers.isEmpty()) {
            bcUsers = userRepository.findActiveUsersByRoleNameContaining("Coordinator");
        }

        if (bcUsers.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Không tìm thấy người quản lý/điều phối viên (BC) nào trên hệ thống."));
        }

        // Gửi thông báo cho
        for (User bc : bcUsers) {
            Notification notif = Notification.builder()
                    .recipient(bc)
                    .title("Yêu cầu bổ sung hàng gấp")
                    .content("Sản phẩm " + sku.getProduct().getName() + " (SKU: " + sku.getCode() + ") đang ở mức tồn kho chạm đáy (" + sku.getStockQuantity() + "/" + sku.getMinimumThreshold() + "). Cần nhập bổ sung gấp!")
                    .eventType(Notification.NotificationEventType.REPLENISHMENT_REQUEST)
                    .isRead(false)
                    .linkUrl("/coordinator/purchase-orders/create?skuCode=" + sku.getCode())
                    .build();
            notificationRepository.save(notif);
        }

        return ResponseEntity.ok(Map.of("message", "Đã gửi yêu cầu nhập hàng tới Điều phối viên (BC) thành công!"));
    }
}
