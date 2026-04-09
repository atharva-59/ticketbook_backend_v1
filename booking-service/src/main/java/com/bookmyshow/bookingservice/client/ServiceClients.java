package com.bookmyshow.bookingservice.client;

import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * All outbound HTTP calls to sibling services live here.
 * Phase 2: these will be replaced by Kafka producers.
 */
@Component
@RequiredArgsConstructor
public class ServiceClients {

    private final RestTemplate restTemplate;

    @Value("${services.movie-service.url}")
    private String movieServiceUrl;

    @Value("${services.payment-service.url}")
    private String paymentServiceUrl;

    @Value("${services.notification-service.url}")
    private String notificationServiceUrl;

    /* ─── Movie Service ─── */

    public ShowDetails getShow(Long showId) {
        return restTemplate.getForObject(
                movieServiceUrl + "/api/movies/shows/" + showId,
                ShowDetails.class);
    }

    public List<SeatDetails> getSeats(Long showId) {
        ResponseEntity<List<SeatDetails>> resp = restTemplate.exchange(
                movieServiceUrl + "/api/movies/shows/" + showId + "/seats",
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<SeatDetails>>() {});
        return resp.getBody();
    }

    public void markSeatsBooked(List<Long> seatIds) {
        updateSeatStatus(seatIds, "BOOKED");
    }

    public void markSeatsAvailable(List<Long> seatIds) {
        updateSeatStatus(seatIds, "AVAILABLE");
    }

    private void updateSeatStatus(List<Long> seatIds, String status) {
        HttpEntity<SeatStatusBody> entity = new HttpEntity<>(new SeatStatusBody(seatIds, status));
        restTemplate.exchange(
                movieServiceUrl + "/api/movies/shows/seats/status",
                HttpMethod.PUT, entity, Void.class);
    }

    /* ─── Payment Service ─── */

    public PaymentResult processPayment(Long bookingId, BigDecimal amount, String paymentMethod) {
        HttpEntity<PaymentBody> entity = new HttpEntity<>(new PaymentBody(bookingId, amount, paymentMethod));
        return restTemplate.postForObject(
                paymentServiceUrl + "/api/payments/process",
                entity, PaymentResult.class);
    }

    /* ─── Notification Service ─── */

    public void sendNotification(Long userId, String type, String message, Long bookingId) {
        HttpEntity<NotifBody> entity = new HttpEntity<>(new NotifBody(userId, type, message, bookingId));
        restTemplate.postForObject(
                notificationServiceUrl + "/api/notifications/send",
                entity, Void.class);
    }

    /* ─── Inner DTOs (mirrors remote services, no shared lib needed) ─── */

    @Data public static class ShowDetails {
        private Long          id;
        private Long          movieId;
        private String        movieTitle;
        private String        theaterName;
        private String        theaterCity;
        private LocalDateTime showTime;
        private BigDecimal    price;
        private Integer       availableSeats;
        private String        status;
    }

    @Data public static class SeatDetails {
        private Long   id;
        private String seatNumber;
        private String category;
        private String status;
    }

    @Data public static class PaymentResult {
        private String paymentId;
        private String status;   // SUCCESS | FAILED
    }

    @Data static class SeatStatusBody {
        private List<Long> seatIds;
        private String     status;
        SeatStatusBody(List<Long> seatIds, String status) { this.seatIds = seatIds; this.status = status; }
    }

    @Data static class PaymentBody {
        private Long       bookingId;
        private BigDecimal amount;
        private String     paymentMethod;
        PaymentBody(Long b, BigDecimal a, String m) { bookingId = b; amount = a; paymentMethod = m; }
    }

    @Data static class NotifBody {
        private Long   userId;
        private String type;
        private String message;
        private Long   bookingId;
        NotifBody(Long u, String t, String m, Long b) { userId = u; type = t; message = m; bookingId = b; }
    }
}
