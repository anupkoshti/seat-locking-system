package com.bookingapp.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeatLockResponse {
    
    private boolean success;
    private String message;
    private Long seatBookingId;
    private LocalDateTime lockExpiry;
    private String correlationId;
    private int lockDurationSeconds;
    
    public static SeatLockResponse success(Long seatBookingId, LocalDateTime lockExpiry, 
                                         String correlationId, int lockDurationSeconds) {
        return SeatLockResponse.builder()
                .success(true)
                .message("Seat locked successfully")
                .seatBookingId(seatBookingId)
                .lockExpiry(lockExpiry)
                .correlationId(correlationId)
                .lockDurationSeconds(lockDurationSeconds)
                .build();
    }
    
    public static SeatLockResponse failure(String message) {
        return SeatLockResponse.builder()
                .success(false)
                .message(message)
                .build();
    }
}