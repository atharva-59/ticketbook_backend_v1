package com.bookmyshow.paymentservice.kafka.consumer;

import com.bookmyshow.paymentservice.entity.Payment;
import com.bookmyshow.paymentservice.kafka.event.BookingCreatedEvent;
import com.bookmyshow.paymentservice.kafka.event.PaymentProcessedEvent;
import com.bookmyshow.paymentservice.kafka.producer.PaymentEventProducer;
import com.bookmyshow.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * SAGA Step 1 (Payment Service side):
 *
 * Consumes booking-created → processes payment → publishes payment-processed.
 *
 * SUCCESS → Payment record saved, PaymentProcessedEvent(SUCCESS) published
 * FAILURE → Payment record saved (FAILED), PaymentProcessedEvent(FAILED) published
 *           → booking-service will compensate (cancel booking + release Redis lock)
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingEventConsumer {

    private final PaymentRepository    paymentRepository;
    private final PaymentEventProducer paymentEventProducer;

    @Value("${payment.simulation.success-rate:0.9}")
    private double successRate;

    @KafkaListener(
            topics          = "${kafka.topic.booking-created}",
            groupId         = "${spring.kafka.consumer.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onBookingCreated(
            @Payload BookingCreatedEvent event,
            @Header(KafkaHeaders.RECEIVED_TOPIC)     String topic,
            @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
            @Header(KafkaHeaders.OFFSET)             long offset) {

        log.info("📨 [Kafka] BookingCreatedEvent received | bookingId={} | amount={} | method={} | partition={} | offset={}",
                event.getBookingId(), event.getTotalAmount(), event.getPaymentMethod(), partition, offset);

        // ── Idempotency: skip if already processed ──────────────────
        if (paymentRepository.existsByBookingId(event.getBookingId())) {
            log.warn("⚠️  Payment already processed for bookingId={}. Skipping duplicate.", event.getBookingId());
            return;
        }

        // ── Simulate payment gateway call ───────────────────────────
        boolean success = Math.random() < successRate;

        Payment payment = Payment.builder()
                .bookingId(event.getBookingId())
                .userId(event.getUserId())
                .amount(event.getTotalAmount())
                .paymentMethod(event.getPaymentMethod())
                .status(success ? Payment.PaymentStatus.SUCCESS : Payment.PaymentStatus.FAILED)
                .transactionId(success ? "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase() : null)
                .failureReason(success ? null : simulateFailureReason(event.getPaymentMethod()))
                .processedAt(LocalDateTime.now())
                .build();

        paymentRepository.save(payment);

        // ── Publish result to Kafka ──────────────────────────────────
        PaymentProcessedEvent resultEvent = PaymentProcessedEvent.builder()
                .bookingId(event.getBookingId())
                .userId(event.getUserId())
                .paymentId(payment.getTransactionId())
                .status(success ? "SUCCESS" : "FAILED")
                .failureReason(payment.getFailureReason())
                .amount(event.getTotalAmount())
                .paymentMethod(event.getPaymentMethod())
                .seatIds(event.getSeatIds())
                .movieTitle(event.getMovieTitle())
                .theaterName(event.getTheaterName())
                .theaterCity(event.getTheaterCity())
                .seatNumbers(event.getSeatNumbers())
                .processedAt(payment.getProcessedAt())
                .build();

        paymentEventProducer.publishPaymentProcessed(resultEvent);

        log.info("{} Payment {} for bookingId={} | transactionId={}",
                success ? "✅" : "❌",
                success ? "SUCCESS" : "FAILED",
                event.getBookingId(),
                payment.getTransactionId());
    }

    private String simulateFailureReason(String method) {
        String[] reasons = {
                "Insufficient balance",
                "Card declined by bank",
                "UPI timeout",
                "Network error during transaction",
                "Daily limit exceeded"
        };
        return reasons[(int) (Math.random() * reasons.length)];
    }
}
