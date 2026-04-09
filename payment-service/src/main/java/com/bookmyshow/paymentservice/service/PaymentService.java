package com.bookmyshow.paymentservice.service;

import com.bookmyshow.paymentservice.dto.PaymentDTO;
import com.bookmyshow.paymentservice.entity.Payment;
import com.bookmyshow.paymentservice.exception.ResourceNotFoundException;
import com.bookmyshow.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Phase 2 PaymentService
 *
 * Actual payment processing is now done inside BookingEventConsumer (Kafka-driven).
 * This service only handles REST queries for payment status / history.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;

    public PaymentDTO.PaymentResponse getPaymentByBookingId(Long bookingId) {
        Payment payment = paymentRepository.findByBookingId(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Payment not found for bookingId: " + bookingId));
        return toResponse(payment);
    }

    public PaymentDTO.PaymentResponse getPaymentById(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + id));
        return toResponse(payment);
    }

    public List<PaymentDTO.PaymentResponse> getPaymentsByUser(Long userId) {
        return paymentRepository.findByUserId(userId)
                .stream().map(this::toResponse).toList();
    }

    private PaymentDTO.PaymentResponse toResponse(Payment p) {
        PaymentDTO.PaymentResponse r = new PaymentDTO.PaymentResponse();
        r.setId(p.getId());
        r.setTransactionId(p.getTransactionId());
        r.setBookingId(p.getBookingId());
        r.setUserId(p.getUserId());
        r.setAmount(p.getAmount());
        r.setPaymentMethod(p.getPaymentMethod());
        r.setStatus(p.getStatus() != null ? p.getStatus().name() : null);
        r.setFailureReason(p.getFailureReason());
        r.setProcessedAt(p.getProcessedAt());
        r.setCreatedAt(p.getCreatedAt());
        return r;
    }
}
