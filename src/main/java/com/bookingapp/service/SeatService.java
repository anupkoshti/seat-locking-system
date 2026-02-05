package com.bookingapp.service;

import com.bookingapp.dto.SeatDto;
import com.bookingapp.entity.SeatBooking;
import com.bookingapp.repository.SeatBookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class SeatService {
    
    private final SeatBookingRepository seatBookingRepository;
    
    /**
     * Get seat map for a show with real-time status
     */
    @Transactional(readOnly = true)
    public List<SeatDto> getSeatMapForShow(Long showId) {
        log.debug("Fetching seat map for show {}", showId);
        
        List<SeatBooking> seatBookings = seatBookingRepository.findByShowIdWithSeats(showId);
        
        return seatBookings.stream()
                .map(SeatDto::fromSeatBooking)
                .collect(Collectors.toList());
    }
    
    /**
     * Get user's currently locked seats
     */
    @Transactional(readOnly = true)
    public List<SeatDto> getUserLockedSeats(String userId) {
        log.debug("Fetching locked seats for user {}", userId);
        
        LocalDateTime now = LocalDateTime.now();
        List<SeatBooking> lockedSeats = seatBookingRepository.findUserLockedSeats(userId, now);
        
        return lockedSeats.stream()
                .map(SeatDto::fromSeatBooking)
                .collect(Collectors.toList());
    }
    
    /**
     * Get available seat count for a show
     */
    @Transactional(readOnly = true)
    public long getAvailableSeatCount(Long showId) {
        LocalDateTime now = LocalDateTime.now();
        return seatBookingRepository.countAvailableSeats(showId, now);
    }
}