package com.iecms.repository;

import com.iecms.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    @org.springframework.data.jpa.repository.Query("SELECT n.linkUrl FROM Notification n WHERE n.eventType = 'REPLENISHMENT_REQUEST' AND n.isRead = false")
    java.util.List<String> findPendingReplenishmentUrls();

    int countByRecipient_IdAndIsReadFalse(int recipientId);

    java.util.List<Notification> findByRecipient_IdOrderByCreatedAtDesc(int recipientId, org.springframework.data.domain.Pageable pageable);

    java.util.List<Notification> findByRecipient_IdAndIsReadFalseOrderByCreatedAtDesc(int recipientId, org.springframework.data.domain.Pageable pageable);

    @org.springframework.data.jpa.repository.Query("SELECT n FROM Notification n WHERE n.recipient.id = :recipientId " +
            "AND (cast(:startDate as timestamp) IS NULL OR n.createdAt >= :startDate) " +
            "AND (cast(:endDate as timestamp) IS NULL OR n.createdAt <= :endDate) " +
            "AND n.eventType IN :eventTypes " +
            "ORDER BY n.createdAt DESC")
    org.springframework.data.domain.Page<Notification> findFilteredNotifications(
            @org.springframework.data.repository.query.Param("recipientId") int recipientId,
            @org.springframework.data.repository.query.Param("startDate") java.time.LocalDateTime startDate,
            @org.springframework.data.repository.query.Param("endDate") java.time.LocalDateTime endDate,
            @org.springframework.data.repository.query.Param("eventTypes") java.util.List<com.iecms.entity.Notification.NotificationEventType> eventTypes,
            org.springframework.data.domain.Pageable pageable
    );

    @Override
    Optional<Notification> findById(Integer integer);
}
