package com.bookmyshow.bookingservice.kafka.producer;

import com.bookmyshow.bookingservice.kafka.event.BookingCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Publishes booking lifecycle events to Kafka.
 * Uses bookingId as the message key so all events for the same booking
 * land on the same partition (ordering guarantee).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topic.booking-created}")
    private String bookingCreatedTopic;

    /**
     * Fires after a PENDING booking is persisted and seats are Redis-locked.
     * Payment Service will consume this and trigger payment processing.
     */
    public void publishBookingCreated(BookingCreatedEvent event) {
        String key = String.valueOf(event.getBookingId());

        CompletableFuture<SendResult<String, Object>> future =
                kafkaTemplate.send(bookingCreatedTopic, key, event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("✅ [Kafka] BookingCreatedEvent sent | bookingId={} | topic={} | partition={} | offset={}",
                        event.getBookingId(),
                        result.getRecordMetadata().topic(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            } else {
                log.error("❌ [Kafka] Failed to send BookingCreatedEvent | bookingId={} | error={}",
                        event.getBookingId(), ex.getMessage());
            }
        });
    }
}
