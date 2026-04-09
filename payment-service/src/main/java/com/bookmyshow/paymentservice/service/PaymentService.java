package com.bookmyshow.paymentservice.service;

import com.bookmyshow.paymentservice.dto.PaymentDTO;
import com.bookmyshow.paymentservice.entity.Payment;
import com.bookmyshow.paymentservice.exception.BusinessException;
import com.bookmyshow.paymentservice.exception.ResourceNotFoundException;
import com.bookmyshow.paymentservice.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Random;

@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final Random random = new Random();

    @Value("${payment.simulation.success-rate:0.9}")
    private double successRate;

    /**
     * Called by booking-service after seats are locked.
     * Simulates a payment gateway (Razorpay / Stripe style).
     * In production: integrate actual gateway SDK here.
     */
    @Transactional
    public PaymentDTO.PaymentResponse processPayment(PaymentDTO.PaymentRequest req) {

        // Guard: block duplicate payments for the same booking
        boolean alreadyPaid = paymentRepository.findByBookingId(req.getBookingId())
                .stream().anyMatch(p -> p.getStatus() == Payment.PaymentStatus.SUCCESS);
        if (alreadyPaid)
            throw new BusinessException("Payment already processed for booking: " + req.getBookingId());

        Payment.PaymentMethod method;
        try {
            method = Payment.PaymentMethod.valueOf(req.getPaymentMethod().toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new BusinessException("Invalid payment method: " + req.getPaymentMethod()
                    + ". Valid: CARD, UPI, NETBANKING, WALLET");
        }

        // Simulate gateway call
        boolean success = random.nextDouble() < successRate;

        Payment payment = Payment.builder()
                .bookingId(req.getBookingId())
                .amount(req.getAmount())
                .paymentMethod(method)
                .status(success ? Payment.PaymentStatus.SUCCESS : Payment.PaymentStatus.FAILED)
                .failureReason(success ? null : "Simulated gateway decline")
                .build();

        payment = paymentRepository.save(payment);

        log.info("Payment {} for booking {} → {} (method={})",
                payment.getPaymentId(), req.getBookingId(), payment.getStatus(), method);

        return toResponse(payment);
    }

    public PaymentDTO.PaymentResponse getByPaymentId(String paymentId) {
        Payment p = paymentRepository.findByPaymentId(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));
        return toResponse(p);
    }

    public List<PaymentDTO.PaymentResponse> getByBookingId(Long bookingId) {
        return paymentRepository.findByBookingId(bookingId)
                .stream().map(this::toResponse).toList();
    }

    /**
     * Refund: mark existing SUCCESS payment as REFUNDED.
     * In production: call gateway refund API.
     */
    @Transactional
    public PaymentDTO.PaymentResponse refund(String paymentId) {
        Payment payment = paymentRepository.findByPaymentId(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Payment not found: " + paymentId));

        if (payment.getStatus() != Payment.PaymentStatus.SUCCESS)
            throw new BusinessException("Only successful payments can be refunded");

        payment.setStatus(Payment.PaymentStatus.REFUNDED);
        payment = paymentRepository.save(payment);
        log.info("Payment {} refunded for booking {}", paymentId, payment.getBookingId());
        return toResponse(payment);
    }

    private PaymentDTO.PaymentResponse toResponse(Payment p) {
        PaymentDTO.PaymentResponse r = new PaymentDTO.PaymentResponse();
        r.setId(p.getId());
        r.setPaymentId(p.getPaymentId());
        r.setBookingId(p.getBookingId());
        r.setAmount(p.getAmount());
        r.setPaymentMethod(p.getPaymentMethod().name());
        r.setStatus(p.getStatus().name());
        r.setFailureReason(p.getFailureReason());
        r.setCreatedAt(p.getCreatedAt());
        return r;
    }
}
