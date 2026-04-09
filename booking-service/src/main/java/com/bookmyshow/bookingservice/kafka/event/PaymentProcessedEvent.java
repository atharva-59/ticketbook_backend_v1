package com.bookmyshow.bookingservice.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Published to topic: payment-processed
 * Consumed by: booking-service (to confirm/cancel) + notification-service
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentProcessedEvent {

    private Long        bookingId;
    private Long        userId;
    private String      paymentId;
    private String      status;          // SUCCESS | FAILED
    private String      failureReason;
    private BigDecimal  amount;
    private List<Long>  seatIds;         // needed for seat release on failure
    private String      movieTitle;
    private String      theaterName;
    private String      theaterCity;
    private List<String> seatNumbers;
    private LocalDateTime processedAt;
}
