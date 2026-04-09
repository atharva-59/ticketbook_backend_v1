package com.bookmyshow.paymentservice.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class PaymentDTO {

    @Data
    public static class PaymentRequest {
        @NotNull  private Long       bookingId;
        @NotNull  private BigDecimal amount;
        @NotBlank private String     paymentMethod;   // CARD | UPI | NETBANKING | WALLET
    }

    @Data
    public static class PaymentResponse {
        private Long          id;
        private String        paymentId;
        private Long          bookingId;
        private BigDecimal    amount;
        private String        paymentMethod;
        private String        status;
        private String        failureReason;
        private LocalDateTime createdAt;
    }
}
