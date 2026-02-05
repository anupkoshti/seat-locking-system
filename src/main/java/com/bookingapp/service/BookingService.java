package com.bookingapp.service;

import com.bookingapp.dto.BookingRequest;
import com.bookingapp.dto.BookingResponse;
import com.bookingapp.dto.SeatDto;
import com.bookingapp.entity.*;
import com.bookingapp.events.BookingEvent;
import com.bookingapp.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Booking Service - Handles the complete booking flow
 * 
 * Flow:
 * 1. Validate locked seats belong to user
 * 2. Create booking record
 * 3. Convert LOCKED seats to BOOKED
 * 4. Generate payment ID
 * 5. Publish booking event
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BookingService {
    
    private final SeatBookingRepository seatBookingRepository;
    private final BookingRepository bookingRepository;
    private final ShowRepository showRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    
    @Value("${booking.payment-timeout-minutes:5}")
    private int paymentTimeoutMinutes;
    
    /**
     * Create booking from locked seats
     * This converts temporary locks into permanent bookings
     */
    @Transactional
    public BookingResponse createBooking(BookingRequest request) {
        String correlationId = UUID.randomUUID().toString();
        
        log.info("Creating booking for user {} show {} seats {} [correlation: {}]", 
                request.getUserId(), request.getShowId(), request.getSeatIds(), correlationId);
        
        try {
            // 1. Validate show exists
            Optional<Show> showOpt = showRepository.findById(request.getShowId());
            if (showOpt.isEmpty()) {
                return BookingResponse.failure("Show not found");
            }
            Show show = showOpt.get();
            
            // 2. Validate and lock all seats
            List<SeatBooking> seatBookings = new ArrayList<>();
            BigDecimal totalAmount = BigDecimal.ZERO;
            
            for (Long seatId : request.getSeatIds()) {
                Optional<SeatBooking> seatBookingOpt = seatBookingRepository
                        .findByShowIdAndSeatIdWithLock(request.getShowId(), seatId);
                
                if (seatBookingOpt.isEmpty()) {
                    return BookingResponse.failure("Seat " + seatId + " not found");
                }
                
                SeatBooking seatBooking = seatBookingOpt.get();
                
                // Auto-lock available seats or validate if already locked by this user
                if (seatBooking.getStatus() == SeatBooking.BookingStatus.AVAILABLE) {
                    // Auto-lock the seat for this user
                    seatBooking.setStatus(SeatBooking.BookingStatus.LOCKED);
                    seatBooking.setUserId(request.getUserId());
                    seatBooking.setLockExpiry(LocalDateTime.now().plusMinutes(2));
                    seatBookingRepository.save(seatBooking);
                } else if (seatBooking.getStatus() == SeatBooking.BookingStatus.LOCKED) {
                    // Validate seat is locked by this user
                    if (!seatBooking.getUserId().equals(request.getUserId())) {
                        return BookingResponse.failure("Seat " + seatId + " is locked by another user");
                    }
                    // Check lock hasn't expired
                    if (seatBooking.isLockExpired()) {
                        return BookingResponse.failure("Seat " + seatId + " lock has expired");
                    }
                } else {
                    // Seat is already booked
                    return BookingResponse.failure("Seat " + seatId + " is not available");
                }
                
                seatBookings.add(seatBooking);
                totalAmount = totalAmount.add(show.getPrice());
            }
            
            // 3. Create booking record
            String bookingReference = generateBookingReference();
            String paymentId = generatePaymentId();
            LocalDateTime paymentExpiry = LocalDateTime.now().plusMinutes(paymentTimeoutMinutes);
            
            Booking booking = Booking.builder()
                    .userId(request.getUserId())
                    .show(show)
                    .totalAmount(totalAmount)
                    .status(Booking.BookingStatus.PENDING)
                    .paymentId(paymentId)
                    .bookingReference(bookingReference)
                    .build();
            
            booking = bookingRepository.save(booking);
            
            // 4. Convert locked seats to booked
            List<SeatDto> bookedSeats = new ArrayList<>();
            for (SeatBooking seatBooking : seatBookings) {
                seatBooking.setStatus(SeatBooking.BookingStatus.BOOKED);
                seatBooking.setBookingTime(LocalDateTime.now());
                seatBooking.setPaymentId(paymentId);
                seatBooking.setLockExpiry(null); // Clear expiry
                
                seatBookingRepository.save(seatBooking);
                bookedSeats.add(SeatDto.fromSeatBooking(seatBooking));
                
                // Create booking-seat junction
                BookingSeat bookingSeat = BookingSeat.builder()
                        .id(new BookingSeat.BookingSeatId(booking.getId(), seatBooking.getId()))
                        .booking(booking)
                        .seatBooking(seatBooking)
                        .build();
                // Note: You'd save this if you had a BookingSeatRepository
            }
            
            // 5. Publish booking event
            List<Long> seatIds = seatBookings.stream()
                    .map(sb -> sb.getSeat().getId())
                    .collect(Collectors.toList());
            
            BookingEvent event = BookingEvent.bookingConfirmed(
                    booking.getId(),
                    request.getUserId(),
                    request.getShowId(),
                    seatIds,
                    totalAmount,
                    paymentId,
                    bookingReference,
                    correlationId
            );
            
            kafkaTemplate.send("booking-events", event);
            
            log.info("Booking created successfully: bookingId={}, reference={}, amount={} [correlation: {}]",
                    booking.getId(), bookingReference, totalAmount, correlationId);
            
            return BookingResponse.success(
                    booking.getId(),
                    bookingReference,
                    totalAmount,
                    paymentId,
                    paymentExpiry,
                    bookedSeats,
                    correlationId
            );
            
        } catch (Exception e) {
            log.error("Failed to create booking for user {} [correlation: {}]", 
                     request.getUserId(), correlationId, e);
            return BookingResponse.failure("System error: " + e.getMessage());
        }
    }
    
    /**
     * Get booking details
     */
    @Transactional(readOnly = true)
    public Optional<Booking> getBooking(Long bookingId) {
        return bookingRepository.findByIdWithDetails(bookingId);
    }
    
    /**
     * Get user's bookings
     */
    @Transactional(readOnly = true)
    public List<Booking> getUserBookings(String userId) {
        return bookingRepository.findByUserIdWithDetails(userId);
    }
    
    private String generateBookingReference() {
        return "BMS" + System.currentTimeMillis();
    }
    
    private String generatePaymentId() {
        return "PAY" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();
    }
}