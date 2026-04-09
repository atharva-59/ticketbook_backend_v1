package com.bookmyshow.notificationservice.controller;

import com.bookmyshow.notificationservice.dto.NotificationDTO;
import com.bookmyshow.notificationservice.service.NotificationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    /** Internal — called by booking-service; open for direct testing */
    @PostMapping("/send")
    public ResponseEntity<NotificationDTO.NotificationResponse> send(
            @Valid @RequestBody NotificationDTO.NotificationRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(notificationService.send(req));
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
