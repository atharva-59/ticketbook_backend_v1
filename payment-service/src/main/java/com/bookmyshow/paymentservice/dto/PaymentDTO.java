package com.bookmyshow.paymentservice.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentDTO {

    @Data
    public static class PaymentResponse {
        private Long          id;
        private String        transactionId;
        private Long          bookingId;
        private Long          userId;
        private BigDecimal    amount;
        private String        paymentMethod;
        private String        status;
        private String        failureReason;
        private LocalDateTime processedAt;
        private LocalDateTime createdAt;
    }
}
