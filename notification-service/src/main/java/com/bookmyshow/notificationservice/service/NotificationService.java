package com.bookmyshow.notificationservice.service;

import com.bookmyshow.notificationservice.dto.NotificationDTO;
import com.bookmyshow.notificationservice.entity.Notification;
import com.bookmyshow.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Value("${notification.email.enabled:false}")
    private boolean emailEnabled;

    /**
     * Entry point called by booking-service (REST in Phase 1, Kafka in Phase 2).
     * Persists the notification record + dispatches channel-specific delivery.
     */
    public NotificationDTO.NotificationResponse send(NotificationDTO.NotificationRequest req) {

        Notification.NotificationType type;
        try {
            type = Notification.NotificationType.valueOf(req.getType().toUpperCase());
        } catch (IllegalArgumentException e) {
            type = Notification.NotificationType.GENERAL;
        }

        Notification notification = Notification.builder()
                .userId(req.getUserId())
                .bookingId(req.getBookingId())
                .type(type)
                .message(req.getMessage())
                .status(Notification.NotificationStatus.PENDING)
                .build();

        notification = notificationRepository.save(notification);

        // Dispatch (async in Phase 2)
        boolean delivered = dispatch(notification);

        notification.setStatus(delivered
                ? Notification.NotificationStatus.SENT
                : Notification.NotificationStatus.FAILED);

        if (!delivered) notification.setFailureReason("Delivery channel unavailable");

        notification = notificationRepository.save(notification);
        log.info("[NOTIFICATION] id={} userId={} type={} status={}",
                notification.getId(), notification.getUserId(),
                notification.getType(), notification.getStatus());

        return toResponse(notification);
    }

    /**
     * Dispatch to the appropriate channel.
     * Phase 1: logs only (email flag off by default).
     * Phase 2: push real email/SMS via Kafka consumer.
     */
    private boolean dispatch(Notification n) {
        try {
            if (emailEnabled) {
                sendEmail(n);
            } else {
                // Simulate delivery — just log it clearly
                log.info("========== NOTIFICATION ==========");
                log.info("TO      : userId={}", n.getUserId());
                log.info("TYPE    : {}", n.getType());
                log.info("MESSAGE : {}", n.getMessage());
                log.info("BOOKING : {}", n.getBookingId());
                log.info("==================================");
            }
            return true;
        } catch (Exception e) {
            log.error("Notification dispatch failed: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Stub — wire in JavaMailSender here when email is enabled.
     */
    private void sendEmail(Notification n) {
        // TODO Phase 2: inject JavaMailSender and send real email
        log.info("Email send stub called for userId={}, type={}", n.getUserId(), n.getType());
    }

    public List<NotificationDTO.NotificationResponse> getByUser(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    public List<NotificationDTO.NotificationResponse> getByBooking(Long bookingId) {
        return notificationRepository.findByBookingId(bookingId)
                .stream().map(this::toResponse).toList();
    }

    private NotificationDTO.NotificationResponse toResponse(Notification n) {
        NotificationDTO.NotificationResponse r = new NotificationDTO.NotificationResponse();
        r.setId(n.getId());
        r.setUserId(n.getUserId());
        r.setBookingId(n.getBookingId());
        r.setType(n.getType().name());
        r.setMessage(n.getMessage());
        r.setStatus(n.getStatus().name());
        r.setFailureReason(n.getFailureReason());
        r.setCreatedAt(n.getCreatedAt());
        return r;
    }
}
