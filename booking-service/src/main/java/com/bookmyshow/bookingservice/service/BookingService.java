package com.bookmyshow.bookingservice.service;

import com.bookmyshow.bookingservice.client.ServiceClients;
import com.bookmyshow.bookingservice.dto.BookingDTO;
import com.bookmyshow.bookingservice.entity.Booking;
import com.bookmyshow.bookingservice.exception.BusinessException;
import com.bookmyshow.bookingservice.exception.ResourceNotFoundException;
import com.bookmyshow.bookingservice.kafka.event.BookingCreatedEvent;
import com.bookmyshow.bookingservice.kafka.producer.BookingEventProducer;
import com.bookmyshow.bookingservice.redis.SeatLockService;
import com.bookmyshow.bookingservice.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Phase 2 BookingService
 *
 * Key changes from Phase 1:
 *  ✅ Seat locking via Redis (TTL=5min) — prevents double-booking during payment
 *  ✅ Payment triggered via Kafka event (async) — no blocking REST call to payment-service
 *  ✅ Saga pattern — PaymentResultConsumer handles SUCCESS / FAILURE compensation
 *  ✅ confirmPayment() REST removed — payment is now fully event-driven
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository    bookingRepository;
    private final ServiceClients       serviceClients;
    private final SeatLockService      seatLockService;
    private final BookingEventProducer eventProducer;

    // ─────────────────────────────────────────────────────────────────
    //  STEP 1: createBooking → Redis lock → Kafka publish
    // ─────────────────────────────────────────────────────────────────

    @Transactional
    public BookingDTO.BookingResponse createBooking(BookingDTO.BookingRequest req) {

        // 1. Fetch show from movie-service
        ServiceClients.ShowDetails show = serviceClients.getShow(req.getShowId());
        if (show == null)
            throw new ResourceNotFoundException("Show not found: " + req.getShowId());
        if (!"SCHEDULED".equals(show.getStatus()))
            throw new BusinessException("Show is not available for booking");
        if (show.getAvailableSeats() < req.getSeatIds().size())
            throw new BusinessException("Not enough seats available");

        // 2. Validate seats are AVAILABLE
        List<ServiceClients.SeatDetails> allSeats = serviceClients.getSeats(req.getShowId());
        Set<Long> availableSeatIds = allSeats.stream()
                .filter(s -> "AVAILABLE".equals(s.getStatus()))
                .map(ServiceClients.SeatDetails::getId)
                .collect(Collectors.toSet());

        List<Long>   requestedIds     = req.getSeatIds();
        List<String> requestedNumbers = allSeats.stream()
                .filter(s -> requestedIds.contains(s.getId()))
                .map(ServiceClients.SeatDetails::getSeatNumber)
                .toList();

        for (Long seatId : requestedIds) {
            if (!availableSeatIds.contains(seatId))
                throw new BusinessException("Seat " + seatId + " is not available");
        }

        BigDecimal total = show.getPrice().multiply(BigDecimal.valueOf(requestedIds.size()));

        // 3. Persist PENDING booking
        Booking booking = Booking.builder()
                .userId(req.getUserId())
                .showId(req.getShowId())
                .movieId(show.getMovieId())
                .movieTitle(show.getMovieTitle())
                .theaterName(show.getTheaterName())
                .theaterCity(show.getTheaterCity())
                .showTime(show.getShowTime())
                .seatIds(requestedIds)
                .seatNumbers(requestedNumbers)
                .totalAmount(total)
                .status(Booking.BookingStatus.PENDING)
                .build();
        booking = bookingRepository.save(booking);

        // 4. ✅ Redis seat lock — all-or-nothing across all requested seats
        boolean locked = seatLockService.lockSeats(req.getShowId(), requestedIds, booking.getId());
        if (!locked) {
            booking.setStatus(Booking.BookingStatus.CANCELLED);
            bookingRepository.save(booking);
            throw new BusinessException(
                    "One or more seats are being booked by another user. Please try again.");
        }
        log.info("🔒 Seats Redis-locked | bookingId={} | seats={}", booking.getId(), requestedIds);

        // 5. ✅ Publish booking-created to Kafka → Payment Service picks it up async
        BookingCreatedEvent event = BookingCreatedEvent.builder()
                .bookingId(booking.getId())
                .userId(booking.getUserId())
                .showId(booking.getShowId())
                .movieTitle(booking.getMovieTitle())
                .theaterName(booking.getTheaterName())
                .theaterCity(booking.getTheaterCity())
                .showTime(booking.getShowTime())
                .seatIds(requestedIds)
                .seatNumbers(requestedNumbers)
                .totalAmount(total)
                .paymentMethod(req.getPaymentMethod())
                .createdAt(LocalDateTime.now())
                .build();
        eventProducer.publishBookingCreated(event);

        log.info("📤 [Kafka] booking-created published | bookingId={}", booking.getId());
        return toResponse(booking);
    }

    // ─────────────────────────────────────────────────────────────────
    //  Cancel booking (user-initiated)
    // ─────────────────────────────────────────────────────────────────

    @Transactional
    public BookingDTO.BookingResponse cancelBooking(Long bookingId) {
        Booking booking = findOrThrow(bookingId);

        if (booking.getStatus() == Booking.BookingStatus.CANCELLED)
            throw new BusinessException("Booking is already cancelled");
        if (booking.getStatus() == Booking.BookingStatus.EXPIRED)
            throw new BusinessException("Booking has expired");

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        seatLockService.releaseSeatLock(booking.getShowId(), booking.getSeatIds());

        try { serviceClients.markSeatsAvailable(booking.getSeatIds()); }
        catch (Exception e) { log.error("Failed to release seats in movie-service for booking {}", bookingId); }

        try {
            serviceClients.sendNotification(booking.getUserId(), "BOOKING_CANCELLED",
                    "Your booking #" + bookingId + " has been cancelled.", bookingId);
        } catch (Exception e) { log.warn("Cancel notification failed for booking {}", bookingId); }

        log.info("❌ Booking {} CANCELLED by user", bookingId);
        return toResponse(booking);
    }

    // ─────────────────────────────────────────────────────────────────
    //  Queries
    // ─────────────────────────────────────────────────────────────────

    public BookingDTO.BookingResponse getBooking(Long id) {
        return toResponse(findOrThrow(id));
    }

    public List<BookingDTO.BookingResponse> getBookingsByUser(Long userId) {
        return bookingRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toResponse).toList();
    }

    public List<BookingDTO.BookingResponse> getBookingsByShow(Long showId) {
        return bookingRepository.findByShowId(showId)
                .stream().map(this::toResponse).toList();
    }

    // ─────────────────────────────────────────────────────────────────
    //  Helpers
    // ─────────────────────────────────────────────────────────────────

    private Booking findOrThrow(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    private BookingDTO.BookingResponse toResponse(Booking b) {
        BookingDTO.BookingResponse r = new BookingDTO.BookingResponse();
        r.setId(b.getId());
        r.setUserId(b.getUserId());
        r.setShowId(b.getShowId());
        r.setMovieTitle(b.getMovieTitle());
        r.setTheaterName(b.getTheaterName());
        r.setTheaterCity(b.getTheaterCity());
        r.setShowTime(b.getShowTime());
        r.setSeatNumbers(b.getSeatNumbers());
        r.setTotalAmount(b.getTotalAmount());
        r.setStatus(b.getStatus().name());
        r.setPaymentId(b.getPaymentId());
        r.setCreatedAt(b.getCreatedAt());
        return r;
    }
}
