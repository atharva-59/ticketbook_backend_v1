package com.bookmyshow.notificationservice.controller;

import com.bookmyshow.notificationservice.dto.NotificationDTO;
import com.bookmyshow.notificationservice.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Phase 2: Notifications are primarily driven by Kafka events.
 * POST /send is kept for backward-compat with direct REST calls (e.g. cancel flow).
 */
@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /** Backward-compat REST endpoint — used by booking-service cancel flow */
    @PostMapping("/send")
    public ResponseEntity<NotificationDTO.NotificationResponse> send(
            @Valid @RequestBody NotificationDTO.NotificationRequest req) {
        return ResponseEntity.ok(notificationService.sendNotification(req));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<NotificationDTO.NotificationResponse>> getByUser(
            @PathVariable Long userId) {
        return ResponseEntity.ok(notificationService.getByUser(userId));
    }

    @GetMapping("/booking/{bookingId}")
    public ResponseEntity<List<NotificationDTO.NotificationResponse>> getByBooking(
            @PathVariable Long bookingId) {
        return ResponseEntity.ok(notificationService.getByBooking(bookingId));
    }
}
