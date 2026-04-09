package com.bookmyshow.paymentservice.controller;

import com.bookmyshow.paymentservice.dto.PaymentDTO;
import com.bookmyshow.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Called by booking-service internally.
     * Can also be called directly for testing.
     */
    @PostMapping("/process")
    public ResponseEntity<PaymentDTO.PaymentResponse> processPayment(
            @Valid @RequestBody PaymentDTO.PaymentRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(paymentService.processPayment(req));
    }

    @GetMapping("/{paymentId}")
    public ResponseEntity<PaymentDTO.PaymentResponse> getByPaymentId(
            @PathVariable String paymentId) {
        return ResponseEntity.ok(paymentService.getByPaymentId(paymentId));
    }

    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<List<PaymentDTO.PaymentResponse>> getByBookingId(
            @PathVariable Long bookingId) {
        return ResponseEntity.ok(paymentService.getByBookingId(bookingId));
    }

    @PutMapping("/{paymentId}/refund")
    public ResponseEntity<PaymentDTO.PaymentResponse> refund(
            @PathVariable String paymentId) {
        return ResponseEntity.ok(paymentService.refund(paymentId));
    }
}
