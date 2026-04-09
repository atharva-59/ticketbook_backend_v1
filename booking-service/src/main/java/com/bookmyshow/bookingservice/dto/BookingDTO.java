package com.bookmyshow.bookingservice.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class BookingDTO {

    @Data
    public static class BookingRequest {
        @NotNull  private Long       userId;
        @NotNull  private Long       showId;
        @NotEmpty private List<Long> seatIds;
    }

    @Data
    public static class BookingResponse {
        private Long          id;
        private Long          userId;
        private Long          showId;
        private String        movieTitle;
        private String        theaterName;
        private String        theaterCity;
        private LocalDateTime showTime;
        private List<String>  seatNumbers;
        private BigDecimal    totalAmount;
        private String        status;
        private String        paymentId;
        private LocalDateTime createdAt;
    }

    @Data
    public static class PaymentRequest {
        @NotNull private Long       bookingId;
        @NotNull private BigDecimal amount;
        @NotNull private String     paymentMethod;  // CARD, UPI, NETBANKING
    }
}
