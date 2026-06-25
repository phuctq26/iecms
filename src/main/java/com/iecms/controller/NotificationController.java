package com.iecms.controller;

import com.iecms.entity.Notification;
import com.iecms.repository.NotificationRepository;
import com.iecms.entity.User;
import com.iecms.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationRepository notificationRepository;
    private final com.iecms.repository.UserRepository userRepository;

    @GetMapping("/unread-count")
    @ResponseBody
    public ResponseEntity<Map<String, Integer>> getUnreadCount(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return ResponseEntity.ok(Map.of("count", 0));
        }

        User user = userRepository.findByEmail(authentication.getName()).orElse(null);
        if (user == null)
            return ResponseEntity.status(401).build();
        int count = notificationRepository.countByRecipient_IdAndIsReadFalse(user.getId());
        return ResponseEntity.ok(Map.of("count", count));
    }

    @GetMapping("/recent")
    @ResponseBody
    public ResponseEntity<?> getRecentNotifications(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return ResponseEntity.ok(List.of());
        }

        User user = userRepository.findByEmail(authentication.getName()).orElse(null);
        if (user == null)
            return ResponseEntity.status(401).build();
        List<Notification> notifications = notificationRepository
                .findByRecipient_IdAndIsReadFalseOrderByCreatedAtDesc(user.getId(), PageRequest.of(0, 10));

        List<Map<String, Object>> dtos = notifications.stream().map(n -> {
            return Map.<String, Object>of(
                    "id", n.getId(),
                    "title", n.getTitle(),
                    "content", n.getContent(),
                    "eventType", n.getEventType() != null ? n.getEventType().name() : "",
                    "read", n.isRead(),
                    "linkUrl", n.getLinkUrl() != null ? n.getLinkUrl() : "",
                    "createdAt", n.getCreatedAt() != null ? n.getCreatedAt().toString() : "");
        }).toList();

        return ResponseEntity.ok(dtos);
    }

    @PostMapping("/mark-read/{id}")
    @ResponseBody
    public ResponseEntity<?> markAsRead(@PathVariable int id, Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            return ResponseEntity.status(401).build();
        }

        User user = userRepository.findByEmail(authentication.getName()).orElse(null);
        if (user == null)
            return ResponseEntity.status(401).build();
        Notification notification = notificationRepository.findById(id).orElse(null);

        if (notification != null && notification.getRecipient().getId() == user.getId()) {
            notification.setRead(true);
            notificationRepository.save(notification);
            return ResponseEntity.ok().build();
        }

        return ResponseEntity.notFound().build();
    }
}
