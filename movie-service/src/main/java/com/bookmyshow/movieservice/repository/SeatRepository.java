package com.bookmyshow.movieservice.repository;

import com.bookmyshow.movieservice.entity.Seat;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SeatRepository extends JpaRepository<Seat, Long> {

    List<Seat> findByShowId(Long showId);

    List<Seat> findByShowIdAndStatus(Long showId, Seat.SeatStatus status);

    Optional<Seat> findByShowIdAndSeatNumber(Long showId, String seatNumber);

    @Modifying
    @Query("UPDATE Seat s SET s.status = :status WHERE s.id IN :ids")
    int updateSeatStatus(@Param("ids") List<Long> ids, @Param("status") Seat.SeatStatus status);

    @Query("SELECT COUNT(s) FROM Seat s WHERE s.show.id = :showId AND s.status = 'AVAILABLE'")
    int countAvailableSeats(@Param("showId") Long showId);
}
