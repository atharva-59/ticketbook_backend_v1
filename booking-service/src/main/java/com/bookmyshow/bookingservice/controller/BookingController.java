package com.bookmyshow.bookingservice.controller;

import com.bookmyshow.bookingservice.dto.BookingDTO;
import com.bookmyshow.bookingservice.redis.SeatLockService;
import com.bookmyshow.bookingservice.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService  bookingService;
    private final SeatLockService seatLockService;

    /**
     * POST /api/bookings
     * Phase 2: Creates PENDING booking → locks seats in Redis → publishes to Kafka.
     * Payment is processed ASYNCHRONOUSLY by payment-service.
     * Poll GET /api/bookings/{id} to check final status.
     */
    @PostMapping
    public ResponseEntity<BookingDTO.BookingResponse> createBooking(
            @Valid @RequestBody BookingDTO.BookingRequest req) {
        BookingDTO.BookingResponse resp = bookingService.createBooking(req);
        resp.setMessage("Booking initiated. Payment processing asynchronously. Poll status at GET /api/bookings/" + resp.getId());
        return ResponseEntity.accepted().body(resp);  // 202 Accepted — async flow
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingDTO.BookingResponse> getBooking(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getBooking(id));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BookingDTO.BookingResponse>> getBookingsByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(bookingService.getBookingsByUser(userId));
    }

    @GetMapping("/show/{showId}")
    public ResponseEntity<List<BookingDTO.BookingResponse>> getBookingsByShow(@PathVariable Long showId) {
        return ResponseEntity.ok(bookingService.getBookingsByShow(showId));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<BookingDTO.BookingResponse> cancelBooking(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.cancelBooking(id));
    }

    /**
     * GET /api/bookings/seat-locks/{showId}
     * Debug endpoint: view all active Redis seat locks for a show.
     */
    @GetMapping("/seat-locks/{showId}")
    public ResponseEntity<Map<String, String>> getSeatLocks(@PathVariable Long showId) {
        return ResponseEntity.ok(seatLockService.getShowLocks(showId));
    }
}
