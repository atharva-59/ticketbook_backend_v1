package com.bookmyshow.notificationservice.kafka.consumer;

import com.bookmyshow.notificationservice.entity.Notification;
import com.bookmyshow.notificationservice.kafka.event.PaymentProcessedEvent;
import com.bookmyshow.notificationservice.repository.NotificationRepository;
import com.bookmyshow.notificationservice.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * Listens to payment-processed topic.
 *
 * SUCCESS → sends booking confirmation notification
 * FAILED  → sends payment failure notification
 *
 * Notifications are persisted to DB regardless of email toggle.
 * In production: integrate SMTP / SMS / push here.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class NotificationConsumer {

    private final NotificationRepository notificationRepository;
    private final NotificationService    notificationService;

    @KafkaListener(
            topics          = "${kafka.topic.payment-processed}",
            groupId         = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onPaymentProcessed(
            @Payload PaymentProcessedEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC)     String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET)             long offset) {

        log.info("📨 [Kafka] PaymentProcessedEvent received in notification-service | bookingId={} | status={} | partition={} | offset={}",
                event.getBookingId(), event.getStatus(), partition, offset);

        boolean success = "SUCCESS".equals(event.getStatus());

        String type    = success ? "BOOKING_CONFIRMED" : "PAYMENT_FAILED";
        String subject = success
                ? "🎬 Your booking is confirmed! | BookMyShow"
                : "❌ Payment failed for your booking | BookMyShow";
        String message = success
                ? buildConfirmationMessage(event)
                : buildFailureMessage(event);

        // ── Persist notification ────────────────────────────────────
        Notification notification = Notification.builder()
                .userId(event.getUserId())
                .bookingId(event.getBookingId())
                .type(type)
                .subject(subject)
                .message(message)
                .status(Notification.NotificationStatus.SENT)
                .sentAt(LocalDateTime.now())
                .build();
        notificationRepository.save(notification);

        // ── Dispatch (log / email) ──────────────────────────────────
        notificationService.dispatch(notification);

        log.info("✅ Notification saved & dispatched | type={} | userId={} | bookingId={}",
                type, event.getUserId(), event.getBookingId());
    }

    // ─────────────────────────────────────────────────────────────────
    //  Message builders
    // ─────────────────────────────────────────────────────────────────

    private String buildConfirmationMessage(PaymentProcessedEvent e) {
        return String.format(
                "Hi! Your booking is CONFIRMED 🎉\n\n" +
                "Movie       : %s\n" +
                "Theatre     : %s, %s\n" +
                "Seats       : %s\n" +
                "Amount Paid : ₹%.2f\n" +
                "Payment ID  : %s\n" +
                "Booking ID  : %d\n\n" +
                "Enjoy the show! 🍿",
                e.getMovieTitle(),
                e.getTheaterName(), e.getTheaterCity(),
                e.getSeatNumbers(),
                e.getAmount(),
                e.getPaymentId(),
                e.getBookingId()
        );
    }

    private String buildFailureMessage(PaymentProcessedEvent e) {
        return String.format(
                "Hi! Unfortunately your payment could not be processed.\n\n" +
                "Movie    : %s\n" +
                "Seats    : %s\n" +
                "Amount   : ₹%.2f\n" +
                "Reason   : %s\n" +
                "Booking  : #%d (Cancelled)\n\n" +
                "Please try booking again. Your seats have been released.",
                e.getMovieTitle(),
                e.getSeatNumbers(),
                e.getAmount(),
                e.getFailureReason(),
                e.getBookingId()
        );
    }
}
