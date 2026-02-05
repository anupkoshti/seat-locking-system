package com.bookingapp.events;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * Base class for all seat-related events
 * These events drive the async workflows in our system
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeatEvent {
    
    private String eventId;
    private String eventType;
    private Long showId;
    private Long seatId;
    private String userId;
    private LocalDateTime timestamp;
    private String correlationId; // For tracking related events
    
    // Factory methods for different event types
    public static SeatEvent seatLocked(Long showId, Long seatId, String userId, String correlationId) {
        return SeatEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType("SEAT_LOCKED")
                .showId(showId)
                .seatId(seatId)
                .userId(userId)
                .correlationId(correlationId)
                .timestamp(LocalDateTime.now())
                .build();
    }
    
    public static SeatEvent seatReleased(Long showId, Long seatId, String userId, String correlationId) {
        return SeatEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType("SEAT_RELEASED")
                .showId(showId)
                .seatId(seatId)
                .userId(userId)
                .correlationId(correlationId)
                .timestamp(LocalDateTime.now())
                .build();
    }
    
    public static SeatEvent lockExpired(Long showId, Long seatId, String userId, String correlationId) {
        return SeatEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType("LOCK_EXPIRED")
                .showId(showId)
                .seatId(seatId)
                .userId(userId)
                .correlationId(correlationId)
                .timestamp(LocalDateTime.now())
                .build();
    }
}