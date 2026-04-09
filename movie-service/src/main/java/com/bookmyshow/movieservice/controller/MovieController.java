package com.bookmyshow.movieservice.controller;

import com.bookmyshow.movieservice.dto.MovieDTO;
import com.bookmyshow.movieservice.service.MovieService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movies")
@RequiredArgsConstructor
public class MovieController {

    private final MovieService movieService;

    /* ── Movie endpoints ── */

    @PostMapping
    public ResponseEntity<MovieDTO.MovieResponse> createMovie(
            @Valid @RequestBody MovieDTO.MovieRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(movieService.createMovie(req));
    }

    @GetMapping
    public ResponseEntity<List<MovieDTO.MovieResponse>> getAllMovies(
            @RequestParam(required = false, defaultValue = "false") boolean activeOnly) {
        return ResponseEntity.ok(activeOnly ? movieService.getActiveMovies() : movieService.getAllMovies());
    }

    @GetMapping("/{id}")
    public ResponseEntity<MovieDTO.MovieResponse> getMovie(@PathVariable Long id) {
        return ResponseEntity.ok(movieService.getMovieById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MovieDTO.MovieResponse> updateMovie(
            @PathVariable Long id, @Valid @RequestBody MovieDTO.MovieRequest req) {
        return ResponseEntity.ok(movieService.updateMovie(id, req));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMovie(@PathVariable Long id) {
        movieService.deleteMovie(id);
        return ResponseEntity.noContent().build();
    }

    /* ── Show endpoints ── */

    @PostMapping("/shows")
    public ResponseEntity<MovieDTO.ShowResponse> createShow(
            @Valid @RequestBody MovieDTO.ShowRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(movieService.createShow(req));
    }

    @GetMapping("/{movieId}/shows")
    public ResponseEntity<List<MovieDTO.ShowResponse>> getShowsByMovie(
            @PathVariable Long movieId) {
        return ResponseEntity.ok(movieService.getShowsByMovie(movieId));
    }

    @GetMapping("/{movieId}/shows/available")
    public ResponseEntity<List<MovieDTO.ShowResponse>> getAvailableShows(
            @PathVariable Long movieId,
            @RequestParam String city) {
        return ResponseEntity.ok(movieService.getAvailableShows(movieId, city));
    }

    @GetMapping("/shows/{showId}")
    public ResponseEntity<MovieDTO.ShowResponse> getShow(@PathVariable Long showId) {
        return ResponseEntity.ok(movieService.getShowById(showId));
    }

    /* ── Seat endpoints ── */

    @GetMapping("/shows/{showId}/seats")
    public ResponseEntity<List<MovieDTO.SeatResponse>> getSeatsByShow(
            @PathVariable Long showId) {
        return ResponseEntity.ok(movieService.getSeatsByShow(showId));
    }

    @GetMapping("/shows/{showId}/seats/available")
    public ResponseEntity<List<MovieDTO.SeatResponse>> getAvailableSeats(
            @PathVariable Long showId) {
        return ResponseEntity.ok(movieService.getAvailableSeats(showId));
    }

    /**
     * Internal endpoint — called by booking-service to mark seats BOOKED / AVAILABLE.
     * In Phase 2 this will be replaced by a Kafka event.
     */
    @PutMapping("/shows/seats/status")
    public ResponseEntity<Void> updateSeatStatus(
            @Valid @RequestBody MovieDTO.SeatStatusUpdateRequest req) {
        movieService.updateSeatStatus(req);
        return ResponseEntity.ok().build();
    }
}
