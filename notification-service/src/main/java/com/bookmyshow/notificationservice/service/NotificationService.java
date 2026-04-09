package com.bookmyshow.notificationservice.service;

import com.bookmyshow.notificationservice.dto.NotificationDTO;
import com.bookmyshow.notificationservice.entity.Notification;
import com.bookmyshow.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Phase 2 NotificationService
 *
 * dispatch() is called by NotificationConsumer after every Kafka event.
 * In log-only mode it prints a formatted notification to console.
 * In production mode: plug in JavaMailSender / Twilio / FCM here.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NotificationRepository notificationRepository;

    @Value("${notification.email.enabled:false}")
    private boolean emailEnabled;

    // ─────────────────────────────────────────────────────────────
    //  Dispatch — called by Kafka consumer after persisting
    // ─────────────────────────────────────────────────────────────

    public void dispatch(Notification notification) {
        if (emailEnabled) {
            sendEmail(notification);
        } else {
            logNotification(notification);
        }
    }

    // ─────────────────────────────────────────────────────────────
    //  REST endpoint: send ad-hoc notification (from other services)
    //  Kept for backward compat with Phase 1 direct REST calls
    // ─────────────────────────────────────────────────────────────

    public NotificationDTO.NotificationResponse sendNotification(
            NotificationDTO.NotificationRequest req) {

        Notification n = Notification.builder()
                .userId(req.getUserId())
                .bookingId(req.getBookingId())
                .type(req.getType())
                .subject("BookMyShow Notification")
                .message(req.getMessage())
                .status(Notification.NotificationStatus.SENT)
                .build();
        notificationRepository.save(n);
        dispatch(n);
        return toResponse(n);
    }

    public List<NotificationDTO.NotificationResponse> getByUser(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    public List<NotificationDTO.NotificationResponse> getByBooking(Long bookingId) {
        return notificationRepository.findByBookingId(bookingId)
                .stream().map(this::toResponse).toList();
    }

    // ─────────────────────────────────────────────────────────────
    //  Private helpers
    // ─────────────────────────────────────────────────────────────

    private void logNotification(Notification n) {
        log.info("\n" +
                "╔══════════════════════════════════════════════════════╗\n" +
                "║           📧  NOTIFICATION  (log-only mode)          ║\n" +
                "╠══════════════════════════════════════════════════════╣\n" +
                "║  To        : userId={}                               \n" +
                "║  Type      : {}                                      \n" +
                "║  Subject   : {}                                      \n" +
                "║  BookingId : {}                                      \n" +
                "╠══════════════════════════════════════════════════════╣\n" +
                "║  Message:                                            \n" +
                "{}                                                     \n" +
                "╚══════════════════════════════════════════════════════╝",
                n.getUserId(), n.getType(), n.getSubject(), n.getBookingId(), n.getMessage());
    }

    private void sendEmail(Notification n) {
        // TODO Phase 3+: inject JavaMailSender and send real email
        log.info("[Email] Sending {} to userId={}", n.getType(), n.getUserId());
    }

    private NotificationDTO.NotificationResponse toResponse(Notification n) {
        NotificationDTO.NotificationResponse r = new NotificationDTO.NotificationResponse();
        r.setId(n.getId());
        r.setUserId(n.getUserId());
        r.setBookingId(n.getBookingId());
        r.setType(n.getType());
        r.setSubject(n.getSubject());
        r.setMessage(n.getMessage());
        r.setStatus(n.getStatus() != null ? n.getStatus().name() : null);
        r.setCreatedAt(n.getCreatedAt());
        return r;
    }
}
