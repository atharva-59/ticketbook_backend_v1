package com.bookmyshow.notificationservice.repository;

import com.bookmyshow.notificationservice.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Notification> findByBookingId(Long bookingId);
    List<Notification> findByStatus(Notification.NotificationStatus status);
}
