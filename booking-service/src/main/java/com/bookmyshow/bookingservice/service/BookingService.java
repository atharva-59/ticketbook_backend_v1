package com.bookmyshow.bookingservice.service;

import com.bookmyshow.bookingservice.client.ServiceClients;
import com.bookmyshow.bookingservice.dto.BookingDTO;
import com.bookmyshow.bookingservice.entity.Booking;
import com.bookmyshow.bookingservice.exception.BusinessException;
import com.bookmyshow.bookingservice.exception.ResourceNotFoundException;
import com.bookmyshow.bookingservice.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class BookingService {

    private final BookingRepository bookingRepository;
    private final ServiceClients    serviceClients;

    /**
     * STEP 1 – Create a PENDING booking.
     * Validates show + seats, persists booking, marks seats BOOKED in movie-service.
     * Client must then call confirmPayment() to finalise.
     */
    @Transactional
    public BookingDTO.BookingResponse createBooking(BookingDTO.BookingRequest req) {

        // 1. Fetch show details from movie-service
        ServiceClients.ShowDetails show = serviceClients.getShow(req.getShowId());
        if (show == null)
            throw new ResourceNotFoundException("Show not found: " + req.getShowId());
        if (!"SCHEDULED".equals(show.getStatus()))
            throw new BusinessException("Show is not available for booking");
        if (show.getAvailableSeats() < req.getSeatIds().size())
            throw new BusinessException("Not enough seats available");

        // 2. Validate requested seats are AVAILABLE
        List<ServiceClients.SeatDetails> allSeats = serviceClients.getSeats(req.getShowId());
        Set<Long> availableSeatIds = allSeats.stream()
                .filter(s -> "AVAILABLE".equals(s.getStatus()))
                .map(ServiceClients.SeatDetails::getId)
                .collect(Collectors.toSet());

        List<Long> requestedIds = req.getSeatIds();
        List<String> requestedNumbers = allSeats.stream()
                .filter(s -> requestedIds.contains(s.getId()))
                .map(ServiceClients.SeatDetails::getSeatNumber)
                .toList();

        for (Long seatId : requestedIds) {
            if (!availableSeatIds.contains(seatId))
                throw new BusinessException("Seat " + seatId + " is already booked or does not belong to this show");
        }

        // 3. Calculate total
        BigDecimal total = show.getPrice().multiply(BigDecimal.valueOf(requestedIds.size()));

        // 4. Persist PENDING booking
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

        // 5. Lock seats in movie-service (Phase 2: Redis TTL instead)
        serviceClients.markSeatsBooked(requestedIds);
        log.info("Booking {} created (PENDING) – seats locked: {}", booking.getId(), requestedIds);

        return toResponse(booking);
    }

    /**
     * STEP 2 – Confirm payment.
     * Calls payment-service → on success marks CONFIRMED, on failure rolls back seats.
     */
    @Transactional
    public BookingDTO.BookingResponse confirmPayment(BookingDTO.PaymentRequest req) {

        Booking booking = findOrThrow(req.getBookingId());

        if (booking.getStatus() != Booking.BookingStatus.PENDING)
            throw new BusinessException("Booking is not in PENDING state");

        // Call payment-service
        ServiceClients.PaymentResult result = serviceClients.processPayment(
                booking.getId(), booking.getTotalAmount(), req.getPaymentMethod());

        if (result != null && "SUCCESS".equals(result.getStatus())) {
            booking.setStatus(Booking.BookingStatus.CONFIRMED);
            booking.setPaymentId(result.getPaymentId());
            bookingRepository.save(booking);
            log.info("Booking {} CONFIRMED – paymentId: {}", booking.getId(), result.getPaymentId());

            // Fire-and-forget notification
            try {
                serviceClients.sendNotification(
                        booking.getUserId(),
                        "BOOKING_CONFIRMED",
                        buildConfirmationMessage(booking),
                        booking.getId());
            } catch (Exception e) {
                log.warn("Notification failed for booking {} – will retry in Phase 2 via Kafka", booking.getId());
            }
        } else {
            // Payment failed – release seats
            booking.setStatus(Booking.BookingStatus.CANCELLED);
            bookingRepository.save(booking);
            serviceClients.markSeatsAvailable(booking.getSeatIds());
            log.warn("Booking {} CANCELLED – payment failed", booking.getId());
            throw new BusinessException("Payment failed. Seats have been released.");
        }

        return toResponse(booking);
    }

    /**
     * Cancel a PENDING or CONFIRMED booking, release seats.
     */
    @Transactional
    public BookingDTO.BookingResponse cancelBooking(Long bookingId) {

        Booking booking = findOrThrow(bookingId);

        if (booking.getStatus() == Booking.BookingStatus.CANCELLED)
            throw new BusinessException("Booking is already cancelled");
        if (booking.getStatus() == Booking.BookingStatus.EXPIRED)
            throw new BusinessException("Booking has expired");

        booking.setStatus(Booking.BookingStatus.CANCELLED);
        bookingRepository.save(booking);

        serviceClients.markSeatsAvailable(booking.getSeatIds());
        log.info("Booking {} CANCELLED – seats released: {}", bookingId, booking.getSeatIds());

        try {
            serviceClients.sendNotification(
                    booking.getUserId(), "BOOKING_CANCELLED",
                    "Your booking #" + bookingId + " has been cancelled.", bookingId);
        } catch (Exception e) {
            log.warn("Cancel notification failed for booking {}", bookingId);
        }

        return toResponse(booking);
    }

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

    /* ─── helpers ─── */

    private Booking findOrThrow(Long id) {
        return bookingRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Booking not found: " + id));
    }

    private String buildConfirmationMessage(Booking b) {
        return String.format("Booking confirmed! %s | %s, %s | Seats: %s | Amount: ₹%.2f | Booking ID: %d",
                b.getMovieTitle(), b.getTheaterName(), b.getTheaterCity(),
                b.getSeatNumbers(), b.getTotalAmount(), b.getId());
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
