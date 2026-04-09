package com.bookmyshow.movieservice.service;

import com.bookmyshow.movieservice.dto.MovieDTO;
import com.bookmyshow.movieservice.entity.Movie;
import com.bookmyshow.movieservice.entity.Seat;
import com.bookmyshow.movieservice.entity.Show;
import com.bookmyshow.movieservice.exception.BusinessException;
import com.bookmyshow.movieservice.exception.ResourceNotFoundException;
import com.bookmyshow.movieservice.repository.MovieRepository;
import com.bookmyshow.movieservice.repository.SeatRepository;
import com.bookmyshow.movieservice.repository.ShowRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MovieService {

    private final MovieRepository movieRepository;
    private final ShowRepository  showRepository;
    private final SeatRepository  seatRepository;

    /* ══════════════════ MOVIE CRUD ══════════════════ */

    public MovieDTO.MovieResponse createMovie(MovieDTO.MovieRequest req) {
        Movie movie = Movie.builder()
                .title(req.getTitle())
                .description(req.getDescription())
                .genre(req.getGenre())
                .language(req.getLanguage())
                .durationMinutes(req.getDurationMinutes())
                .posterUrl(req.getPosterUrl())
                .status(Movie.Status.ACTIVE)
                .build();
        return toMovieResponse(movieRepository.save(movie));
    }

    public List<MovieDTO.MovieResponse> getAllMovies() {
        return movieRepository.findAll().stream().map(this::toMovieResponse).toList();
    }

    public List<MovieDTO.MovieResponse> getActiveMovies() {
        return movieRepository.findByStatus(Movie.Status.ACTIVE)
                .stream().map(this::toMovieResponse).toList();
    }

    public MovieDTO.MovieResponse getMovieById(Long id) {
        return toMovieResponse(findMovieOrThrow(id));
    }

    public MovieDTO.MovieResponse updateMovie(Long id, MovieDTO.MovieRequest req) {
        Movie movie = findMovieOrThrow(id);
        movie.setTitle(req.getTitle());
        movie.setDescription(req.getDescription());
        movie.setGenre(req.getGenre());
        movie.setLanguage(req.getLanguage());
        movie.setDurationMinutes(req.getDurationMinutes());
        movie.setPosterUrl(req.getPosterUrl());
        return toMovieResponse(movieRepository.save(movie));
    }

    public void deleteMovie(Long id) {
        movieRepository.delete(findMovieOrThrow(id));
    }

    /* ══════════════════ SHOW CRUD ══════════════════ */

    @Transactional
    public MovieDTO.ShowResponse createShow(MovieDTO.ShowRequest req) {
        Movie movie = findMovieOrThrow(req.getMovieId());

        if (req.getShowTime().isBefore(LocalDateTime.now()))
            throw new BusinessException("Show time must be in the future");

        Show show = Show.builder()
                .movie(movie)
                .theaterName(req.getTheaterName())
                .theaterCity(req.getTheaterCity())
                .showTime(req.getShowTime())
                .price(req.getPrice())
                .totalSeats(req.getTotalSeats())
                .availableSeats(req.getTotalSeats())
                .status(Show.ShowStatus.SCHEDULED)
                .build();
        show = showRepository.save(show);

        // Auto-generate seats: rows A-Z, cols 1-N
        List<Seat> seats = generateSeats(show, req.getTotalSeats());
        seatRepository.saveAll(seats);

        return toShowResponse(show);
    }

    public List<MovieDTO.ShowResponse> getShowsByMovie(Long movieId) {
        findMovieOrThrow(movieId);
        return showRepository.findByMovieId(movieId).stream().map(this::toShowResponse).toList();
    }

    public List<MovieDTO.ShowResponse> getAvailableShows(Long movieId, String city) {
        return showRepository.findAvailableShows(movieId, city, LocalDateTime.now())
                .stream().map(this::toShowResponse).toList();
    }

    public MovieDTO.ShowResponse getShowById(Long showId) {
        return toShowResponse(findShowOrThrow(showId));
    }

    /* ══════════════════ SEAT OPERATIONS ══════════════════ */

    public List<MovieDTO.SeatResponse> getSeatsByShow(Long showId) {
        findShowOrThrow(showId);
        return seatRepository.findByShowId(showId).stream().map(this::toSeatResponse).toList();
    }

    public List<MovieDTO.SeatResponse> getAvailableSeats(Long showId) {
        findShowOrThrow(showId);
        return seatRepository.findByShowIdAndStatus(showId, Seat.SeatStatus.AVAILABLE)
                .stream().map(this::toSeatResponse).toList();
    }

    /**
     * Called by Booking Service to mark seats as BOOKED (internal API).
     */
    @Transactional
    public void updateSeatStatus(MovieDTO.SeatStatusUpdateRequest req) {
        Seat.SeatStatus newStatus = Seat.SeatStatus.valueOf(req.getStatus());
        int updated = seatRepository.updateSeatStatus(req.getSeatIds(), newStatus);
        if (updated != req.getSeatIds().size())
            throw new BusinessException("Some seat IDs were not found");
    }

    /* ══════════════════ HELPERS ══════════════════ */

    private Movie findMovieOrThrow(Long id) {
        return movieRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Movie not found: " + id));
    }

    private Show findShowOrThrow(Long id) {
        return showRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Show not found: " + id));
    }

    /**
     * Generates seats like A1, A2 … A10, B1 … until totalSeats is reached.
     * First 20% are VIP, next 30% PREMIUM, rest REGULAR.
     */
    private List<Seat> generateSeats(Show show, int totalSeats) {
        List<Seat> seats = new ArrayList<>();
        int seatsPerRow = 10;
        char row = 'A';
        int generated = 0;

        int vipLimit     = (int) Math.ceil(totalSeats * 0.20);
        int premiumLimit = vipLimit + (int) Math.ceil(totalSeats * 0.30);

        while (generated < totalSeats) {
            for (int col = 1; col <= seatsPerRow && generated < totalSeats; col++) {
                generated++;
                Seat.SeatCategory cat = generated <= vipLimit     ? Seat.SeatCategory.VIP
                                      : generated <= premiumLimit ? Seat.SeatCategory.PREMIUM
                                                                   : Seat.SeatCategory.REGULAR;
                seats.add(Seat.builder()
                        .show(show)
                        .seatNumber(row + String.valueOf(col))
                        .category(cat)
                        .status(Seat.SeatStatus.AVAILABLE)
                        .build());
            }
            row++;
        }
        return seats;
    }

    private MovieDTO.MovieResponse toMovieResponse(Movie m) {
        MovieDTO.MovieResponse r = new MovieDTO.MovieResponse();
        r.setId(m.getId());
        r.setTitle(m.getTitle());
        r.setDescription(m.getDescription());
        r.setGenre(m.getGenre());
        r.setLanguage(m.getLanguage());
        r.setDurationMinutes(m.getDurationMinutes());
        r.setPosterUrl(m.getPosterUrl());
        r.setStatus(m.getStatus().name());
        return r;
    }

    private MovieDTO.ShowResponse toShowResponse(Show s) {
        MovieDTO.ShowResponse r = new MovieDTO.ShowResponse();
        r.setId(s.getId());
        r.setMovieId(s.getMovie().getId());
        r.setMovieTitle(s.getMovie().getTitle());
        r.setTheaterName(s.getTheaterName());
        r.setTheaterCity(s.getTheaterCity());
        r.setShowTime(s.getShowTime());
        r.setPrice(s.getPrice());
        r.setTotalSeats(s.getTotalSeats());
        r.setAvailableSeats(s.getAvailableSeats());
        r.setStatus(s.getStatus().name());
        return r;
    }

    private MovieDTO.SeatResponse toSeatResponse(Seat s) {
        MovieDTO.SeatResponse r = new MovieDTO.SeatResponse();
        r.setId(s.getId());
        r.setSeatNumber(s.getSeatNumber());
        r.setCategory(s.getCategory().name());
        r.setStatus(s.getStatus().name());
        return r;
    }
}
