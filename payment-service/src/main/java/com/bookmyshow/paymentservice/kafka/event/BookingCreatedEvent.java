package com.bookmyshow.paymentservice.kafka.event;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Consumed from topic: booking-created
 * Published by: booking-service
 *
 * Payment-service receives this and processes payment asynchronously.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingCreatedEvent {
    private Long          bookingId;
    private Long          userId;
    private Long          showId;
    private String        movieTitle;
    private String        theaterName;
    private String        theaterCity;
    private LocalDateTime showTime;
    private List<Long>    seatIds;
    private List<String>  seatNumbers;
    private BigDecimal    totalAmount;
    private String        paymentMethod;
    private LocalDateTime createdAt;
}
