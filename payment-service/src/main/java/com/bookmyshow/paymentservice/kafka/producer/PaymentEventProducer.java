package com.bookmyshow.paymentservice.kafka.producer;

import com.bookmyshow.paymentservice.kafka.event.PaymentProcessedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * Publishes PaymentProcessedEvent after payment attempt (success or failure).
 * Uses bookingId as key → guarantees ordering on same partition.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PaymentEventProducer {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${kafka.topic.payment-processed}")
    private String paymentProcessedTopic;

    public void publishPaymentProcessed(PaymentProcessedEvent event) {
        String key = String.valueOf(event.getBookingId());

        CompletableFuture<SendResult<String, Object>> future =
                kafkaTemplate.send(paymentProcessedTopic, key, event);

        future.whenComplete((result, ex) -> {
            if (ex == null) {
                log.info("✅ [Kafka] PaymentProcessedEvent sent | bookingId={} | status={} | partition={} | offset={}",
                        event.getBookingId(),
                        event.getStatus(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            } else {
                log.error("❌ [Kafka] Failed to send PaymentProcessedEvent | bookingId={} | error={}",
                        event.getBookingId(), ex.getMessage());
            }
        });
    }
}
