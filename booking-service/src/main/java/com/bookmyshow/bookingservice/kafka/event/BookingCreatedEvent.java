package com.bookmyshow.bookingservice.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Published to topic: booking-created
 * Consumed by: payment-service
 *
 * This is Step 1 of the Saga:
 *  Booking Service creates PENDING booking → fires this event →
 *  Payment Service processes payment → fires payment-processed event →
 *  Booking Service + Notification Service consume result
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingCreatedEvent {

    private Long        bookingId;
    private Long        userId;
    private Long        showId;
    private String      movieTitle;
    private String      theaterName;
    private String      theaterCity;
    private LocalDateTime showTime;
    private List<Long>  seatIds;
    private List<String> seatNumbers;
    private BigDecimal  totalAmount;
    private String      paymentMethod;   // passed from request
    private LocalDateTime createdAt;
}
