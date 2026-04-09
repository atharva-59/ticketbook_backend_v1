package com.bookmyshow.bookingservice.controller;

import com.bookmyshow.bookingservice.dto.BookingDTO;
import com.bookmyshow.bookingservice.service.BookingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {

    private final BookingService bookingService;

    /** Step 1: Reserve seats → returns PENDING booking */
    @PostMapping
    public ResponseEntity<BookingDTO.BookingResponse> createBooking(
            @Valid @RequestBody BookingDTO.BookingRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(bookingService.createBooking(req));
    }

    /** Step 2: Pay → returns CONFIRMED or throws on failure */
    @PostMapping("/confirm-payment")
    public ResponseEntity<BookingDTO.BookingResponse> confirmPayment(
            @Valid @RequestBody BookingDTO.PaymentRequest req) {
        return ResponseEntity.ok(bookingService.confirmPayment(req));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<BookingDTO.BookingResponse> cancelBooking(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.cancelBooking(id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<BookingDTO.BookingResponse> getBooking(@PathVariable Long id) {
        return ResponseEntity.ok(bookingService.getBooking(id));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<BookingDTO.BookingResponse>> getByUser(@PathVariable Long userId) {
        return ResponseEntity.ok(bookingService.getBookingsByUser(userId));
    }

    @GetMapping("/show/{showId}")
    public ResponseEntity<List<BookingDTO.BookingResponse>> getByShow(@PathVariable Long showId) {
        return ResponseEntity.ok(bookingService.getBookingsByShow(showId));
    }
}
