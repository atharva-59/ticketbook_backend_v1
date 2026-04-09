package com.bookmyshow.apigateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/user-service")
    public ResponseEntity<Map<String, Object>> userFallback() {
        return fallback("user-service");
    }

    @GetMapping("/movie-service")
    public ResponseEntity<Map<String, Object>> movieFallback() {
        return fallback("movie-service");
    }

    @GetMapping("/booking-service")
    public ResponseEntity<Map<String, Object>> bookingFallback() {
        return fallback("booking-service");
    }

    @GetMapping("/payment-service")
    public ResponseEntity<Map<String, Object>> paymentFallback() {
        return fallback("payment-service");
    }

    @GetMapping("/notification-service")
    public ResponseEntity<Map<String, Object>> notificationFallback() {
        return fallback("notification-service");
    }

    private ResponseEntity<Map<String, Object>> fallback(String service) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "timestamp", LocalDateTime.now().toString(),
                "status", 503,
                "error", "Service Unavailable",
                "message", service + " is currently unavailable. Please try again later."
        ));
    }
}
