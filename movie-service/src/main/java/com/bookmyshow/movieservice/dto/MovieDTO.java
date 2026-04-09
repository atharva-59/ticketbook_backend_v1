package com.bookmyshow.movieservice.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public class MovieDTO {

    /* ─── Movie ─── */

    @Data
    public static class MovieRequest {
        @NotBlank private String title;
        private String description;
        @NotBlank private String genre;
        @NotBlank private String language;
        @Min(1)   private Integer durationMinutes;
        private String posterUrl;
    }

    @Data
    public static class MovieResponse {
        private Long   id;
        private String title;
        private String description;
        private String genre;
        private String language;
        private Integer durationMinutes;
        private String posterUrl;
        private String status;
    }

    /* ─── Show ─── */

    @Data
    public static class ShowRequest {
        @NotNull  private Long          movieId;
        @NotBlank private String        theaterName;
        @NotBlank private String        theaterCity;
        @NotNull  private LocalDateTime showTime;
        @NotNull  private BigDecimal    price;
        @Min(1)   private Integer       totalSeats;
    }

    @Data
    public static class ShowResponse {
        private Long          id;
        private Long          movieId;
        private String        movieTitle;
        private String        theaterName;
        private String        theaterCity;
        private LocalDateTime showTime;
        private BigDecimal    price;
        private Integer       totalSeats;
        private Integer       availableSeats;
        private String        status;
    }

    /* ─── Seat ─── */

    @Data
    public static class SeatResponse {
        private Long   id;
        private String seatNumber;
        private String category;
        private String status;
    }

    @Data
    public static class SeatStatusUpdateRequest {
        @NotNull private List<Long> seatIds;
        @NotBlank private String    status;   // AVAILABLE | BOOKED
    }
}
