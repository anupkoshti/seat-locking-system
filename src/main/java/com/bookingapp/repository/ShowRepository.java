package com.bookingapp.repository;

import com.bookingapp.entity.Show;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ShowRepository extends JpaRepository<Show, Long> {
    
    @Query("SELECT s FROM Show s " +
           "JOIN FETCH s.movie m " +
           "JOIN FETCH s.theater t " +
           "WHERE s.movie.id = :movieId " +
           "AND s.showTime >= :fromTime " +
           "ORDER BY s.showTime")
    List<Show> findByMovieIdAndShowTimeAfter(@Param("movieId") Long movieId, 
                                            @Param("fromTime") LocalDateTime fromTime);
    
    @Query("SELECT s FROM Show s " +
           "JOIN FETCH s.movie m " +
           "JOIN FETCH s.theater t " +
           "WHERE s.theater.id = :theaterId " +
           "AND s.showTime >= :fromTime " +
           "ORDER BY s.showTime")
    List<Show> findByTheaterIdAndShowTimeAfter(@Param("theaterId") Long theaterId, 
                                              @Param("fromTime") LocalDateTime fromTime);
    
    @Query("SELECT s FROM Show s " +
           "JOIN FETCH s.movie m " +
           "JOIN FETCH s.theater t " +
           "WHERE s.showTime BETWEEN :startTime AND :endTime " +
           "ORDER BY s.showTime")
    List<Show> findByShowTimeBetween(@Param("startTime") LocalDateTime startTime, 
                                    @Param("endTime") LocalDateTime endTime);
}