package com.bookmyshow.paymentservice.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payments")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String paymentId;   // UUID, returned to booking-service

    @Column(nullable = false)
    private Long bookingId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    private PaymentStatus status;

    private String failureReason;

    @CreationTimestamp
    private LocalDateTime createdAt;

    @PrePersist
    public void generatePaymentId() {
        if (this.paymentId == null) {
            this.paymentId = "PAY-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
    }

    public enum PaymentMethod { CARD, UPI, NETBANKING, WALLET }

    public enum PaymentStatus { SUCCESS, FAILED, PENDING, REFUNDED }
}
