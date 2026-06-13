package com.iecms.repository;

import com.iecms.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    @org.springframework.data.jpa.repository.Query("SELECT n.linkUrl FROM Notification n WHERE n.eventType = 'REPLENISHMENT_REQUEST' AND n.isRead = false")
    java.util.List<String> findPendingReplenishmentUrls();
}
