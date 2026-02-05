package com.bookingapp.repository;

import com.bookingapp.entity.Booking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface BookingRepository extends JpaRepository<Booking, Long> {
    
    List<Booking> findByUserIdOrderByCreatedAtDesc(String userId);
    
    Optional<Booking> findByBookingReference(String bookingReference);
    
    Optional<Booking> findByPaymentId(String paymentId);
    
    @Query("SELECT b FROM Booking b " +
           "WHERE b.status = 'PENDING' " +
           "AND b.createdAt < :expiredBefore")
    List<Booking> findExpiredPendingBookings(@Param("expiredBefore") LocalDateTime expiredBefore);
    
    @Query("SELECT b FROM Booking b " +
           "JOIN FETCH b.show s " +
           "JOIN FETCH s.movie m " +
           "JOIN FETCH s.theater t " +
           "WHERE b.userId = :userId " +
           "ORDER BY b.createdAt DESC")
    List<Booking> findByUserIdWithDetails(@Param("userId") String userId);
    
    @Query("SELECT b FROM Booking b " +
           "JOIN FETCH b.show s " +
           "JOIN FETCH s.movie m " +
           "JOIN FETCH s.theater t " +
           "LEFT JOIN FETCH b.bookingSeats bs " +
           "LEFT JOIN FETCH bs.seatBooking sb " +
           "LEFT JOIN FETCH sb.seat " +
           "WHERE b.id = :bookingId")
    Optional<Booking> findByIdWithDetails(@Param("bookingId") Long bookingId);
}