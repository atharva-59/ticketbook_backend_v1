package com.bookmyshow.movieservice.repository;

import com.bookmyshow.movieservice.entity.Show;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ShowRepository extends JpaRepository<Show, Long> {

    List<Show> findByMovieId(Long movieId);

    List<Show> findByTheaterCityIgnoreCaseAndShowTimeAfter(String city, LocalDateTime after);

    @Query("SELECT s FROM Show s WHERE s.movie.id = :movieId AND s.theaterCity = :city AND s.showTime > :now")
    List<Show> findAvailableShows(@Param("movieId") Long movieId,
                                  @Param("city") String city,
                                  @Param("now") LocalDateTime now);

    List<Show> findByStatus(Show.ShowStatus status);
}
