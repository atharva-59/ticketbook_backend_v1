package com.bookmyshow.bookingservice.kafka.consumer;

import com.bookmyshow.bookingservice.client.ServiceClients;
import com.bookmyshow.bookingservice.entity.Booking;
import com.bookmyshow.bookingservice.kafka.event.PaymentProcessedEvent;
import com.bookmyshow.bookingservice.redis.SeatLockService;
import com.bookmyshow.bookingservice.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * SAGA Step 2 (Booking Service side):
 *
 *  Consumes payment-processed events from payment-service.
 *
 *  SUCCESS path → marks booking CONFIRMED, releases Redis locks cleanly
 *  FAILURE path → marks booking CANCELLED, releases Redis locks, restores seat status in movie-service
 *
 * This replaces the synchronous confirmPayment() REST call from Phase 1.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentResultConsumer {

    private final BookingRepository bookingRepository;
    private final SeatLockService   seatLockService;
    private final ServiceClients    serviceClients;

    @Transactional
    @KafkaListener(
            topics   = "${kafka.topic.payment-processed}",
            groupId  = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onPaymentProcessed(
            @Payload PaymentProcessedEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC) String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET) long offset) {

        log.info("📨 [Kafka] PaymentProcessedEvent received | bookingId={} | status={} | topic={} | partition={} | offset={}",
                event.getBookingId(), event.getStatus(), topic, partition, offset);

        Booking booking = bookingRepository.findById(event.getBookingId()).orElse(null);
        if (booking == null) {
            log.error("❌ Booking not found for id={} — cannot process payment result", event.getBookingId());
            return;
        }

        // Idempotency check — already processed
        if (booking.getStatus() != Booking.BookingStatus.PENDING) {
            log.warn("⚠️  Booking {} is already in status {}. Skipping duplicate event.",
                    booking.getId(), booking.getStatus());
            return;
        }

        if ("SUCCESS".equals(event.getStatus())) {
            // ── SAGA SUCCESS: Confirm booking ────────────────────────
            booking.setStatus(Booking.BookingStatus.CONFIRMED);
            booking.setPaymentId(event.getPaymentId());
            bookingRepository.save(booking);

            // Clean up Redis locks (seats already marked BOOKED via movie-service)
            seatLockService.releaseSeatLock(booking.getShowId(), booking.getSeatIds());

            log.info("✅ Booking {} CONFIRMED | paymentId={}", booking.getId(), event.getPaymentId());

        } else {
            // ── SAGA COMPENSATION: Cancel booking + release seats ────
            booking.setStatus(Booking.BookingStatus.CANCELLED);
            bookingRepository.save(booking);

            // Release Redis lock
            seatLockService.releaseSeatLock(booking.getShowId(), booking.getSeatIds());

            // Restore seats in movie-service (make AVAILABLE again)
            try {
                serviceClients.markSeatsAvailable(booking.getSeatIds());
            } catch (Exception e) {
                log.error("❌ Failed to release seats in movie-service for booking {} | error={}",
                        booking.getId(), e.getMessage());
            }

            log.warn("❌ Booking {} CANCELLED | reason={}", booking.getId(), event.getFailureReason());
        }
    }
}
