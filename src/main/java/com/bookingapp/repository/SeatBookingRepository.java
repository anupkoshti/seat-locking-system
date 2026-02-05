package com.bookingapp.repository;

import com.bookingapp.entity.SeatBooking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for SeatBooking with critical locking mechanisms
 * This is where we implement pessimistic locking to prevent race conditions
 */
@Repository
public interface SeatBookingRepository extends JpaRepository<SeatBooking, Long> {
    
    /**
     * PESSIMISTIC LOCK - The heart of our concurrency control
     * This query locks the row until transaction commits
     * Prevents multiple users from booking the same seat
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT sb FROM SeatBooking sb WHERE sb.show.id = :showId AND sb.seat.id = :seatId")
    Optional<SeatBooking> findByShowIdAndSeatIdWithLock(@Param("showId") Long showId, 
                                                        @Param("seatId") Long seatId);
    
    /**
     * Find seat booking without lock (for read-only operations)
     */
    @Query("SELECT sb FROM SeatBooking sb WHERE sb.show.id = :showId AND sb.seat.id = :seatId")
    Optional<SeatBooking> findByShowIdAndSeatId(@Param("showId") Long showId, 
                                               @Param("seatId") Long seatId);
    
    /**
     * Get all seat bookings for a show (for seat map display)
     */
    @Query("SELECT sb FROM SeatBooking sb " +
           "JOIN FETCH sb.seat s " +
           "WHERE sb.show.id = :showId " +
           "ORDER BY s.rowNumber, s.seatNumber")
    List<SeatBooking> findByShowIdWithSeats(@Param("showId") Long showId);
    
    /**
     * Find expired locks that need cleanup
     * Critical for preventing deadlocks and freeing up seats
     */
    @Query("SELECT sb FROM SeatBooking sb " +
           "WHERE sb.status = 'LOCKED' " +
           "AND sb.lockExpiry < :currentTime")
    List<SeatBooking> findExpiredLocks(@Param("currentTime") LocalDateTime currentTime);
    
    /**
     * Bulk update expired locks to AVAILABLE
     * Optimized cleanup operation
     */
    @Modifying
    @Query("UPDATE SeatBooking sb " +
           "SET sb.status = 'AVAILABLE', sb.userId = 'system', sb.lockExpiry = null " +
           "WHERE sb.status = 'LOCKED' " +
           "AND sb.lockExpiry < :currentTime")
    int releaseExpiredLocks(@Param("currentTime") LocalDateTime currentTime);
    
    /**
     * Find user's locked seats (for timeout warnings)
     */
    @Query("SELECT sb FROM SeatBooking sb " +
           "WHERE sb.userId = :userId " +
           "AND sb.status = 'LOCKED' " +
           "AND sb.lockExpiry > :currentTime")
    List<SeatBooking> findUserLockedSeats(@Param("userId") String userId, 
                                         @Param("currentTime") LocalDateTime currentTime);
    
    /**
     * Count available seats for a show
     */
    @Query("SELECT COUNT(sb) FROM SeatBooking sb " +
           "WHERE sb.show.id = :showId " +
           "AND (sb.status = 'AVAILABLE' OR " +
           "     (sb.status = 'LOCKED' AND sb.lockExpiry < :currentTime))")
    long countAvailableSeats(@Param("showId") Long showId, 
                            @Param("currentTime") LocalDateTime currentTime);
}