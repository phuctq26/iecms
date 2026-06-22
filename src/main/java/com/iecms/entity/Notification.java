package com.iecms.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "notifications")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
@Builder
@ToString(exclude = {"recipient"})
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "recipient_id", nullable = false)
    private User recipient;

    @Column(name = "title", nullable = false)
    private String title;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private NotificationEventType eventType;

    @Column(name = "is_read", nullable = false)
    private boolean isRead;

    @Column(name = "link_url", length = 555)
    private String linkUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    @CreationTimestamp
    private LocalDateTime createdAt;

    public enum NotificationEventType {
        PO_PENDING_APPROVAL("Chờ duyệt nhập kho"),
        PO_REJECTED("Từ chối nhập kho"),
        PO_READY_TO_RECEIVE("Sẵn sàng nhập kho"),
        SO_PENDING_APPROVAL("Chờ duyệt xuất kho"),
        SO_REJECTED("Từ chối xuất kho"),
        SO_READY_TO_PICK("Sẵn sàng nhặt hàng"),
        SO_CANCELLED("Hủy xuất kho"),
        SO_SHORT_PICK_EXCEPTION("Lỗi nhặt thiếu hàng"),
        SKU_LOW_STOCK("Sắp hết hàng"),
        REPLENISHMENT_REQUEST("Yêu cầu nhập bù");

        private final String description;

        NotificationEventType(String description) {
            this.description = description;
        }

        public String getDescription() {
            return description;
        }
    }
}
