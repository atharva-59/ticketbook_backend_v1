package com.bookmyshow.paymentservice.repository;

import com.bookmyshow.paymentservice.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByBookingId(Long bookingId);

    List<Payment> findByUserId(Long userId);

    // ✅ Used for idempotency check in consumer
    boolean existsByBookingId(Long bookingId);
}
