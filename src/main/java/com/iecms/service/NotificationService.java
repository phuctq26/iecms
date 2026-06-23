package com.iecms.service;

import com.iecms.entity.Notification;
import com.iecms.entity.Notification.NotificationEventType;
import com.iecms.entity.User;
import com.iecms.repository.NotificationRepository;
import com.iecms.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    /**
     * Gửi thông báo đến một user cụ thể
     */
    @Transactional
    public void sendNotification(User recipient, NotificationEventType eventType, String title, String content, String linkUrl) {
        if (recipient == null) return;

        Notification notification = Notification.builder()
                .recipient(recipient)
                .eventType(eventType)
                .title(title)
                .content(content)
                .linkUrl(linkUrl)
                .isRead(false)
                .build();

        notificationRepository.save(notification);
    }

    /**
     * Gửi thông báo đến tất cả các user thuộc một vai trò (Role) cụ thể
     * Ví dụ: roleKeyword = "MANAGER" hoặc "COORDINATOR"
     */
    @Transactional
    public void sendNotificationToRole(String roleKeyword, NotificationEventType eventType, String title, String content, String linkUrl) {
        List<User> targetUsers = userRepository.findActiveUsersByRoleNameContaining(roleKeyword);
        for (User user : targetUsers) {
            sendNotification(user, eventType, title, content, linkUrl);
        }
    }
    @Transactional
    public String markIsReadAndGetUrl(Integer id){
        Notification notification = notificationRepository.findById(id).orElseThrow(()->new IllegalArgumentException("Không tìm thấy thông báo"));
        notification.setRead(true);
        return notification.getLinkUrl();

    }
}
