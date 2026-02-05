package com.bookingapp.service;

import com.bookingapp.dto.SeatDto;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Redis Pub/Sub Service for Real-Time Seat Updates
 * 
 * This service publishes seat status changes to Redis channels
 * which are then broadcast to all connected WebSocket clients
 * 
 * Flow:
 * 1. User locks seat → Publish to Redis channel
 * 2. Redis broadcasts to all subscribers
 * 3. WebSocket handler receives and sends to all clients
 * 4. All users see update instantly (< 100ms)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RedisPubSubService {
    
    private final RedisTemplate<String, Object> redisTemplate;
    private final ObjectMapper objectMapper;
    
    private static final String SEAT_UPDATE_CHANNEL = "seat-updates";
    
    /**
     * Publish seat status change to Redis
     * All subscribers will receive this instantly
     */
    public void publishSeatUpdate(Long showId, SeatDto seatDto) {
        try {
            SeatUpdateMessage message = SeatUpdateMessage.builder()
                    .showId(showId)
                    .seatId(seatDto.getSeatId())
                    .status(seatDto.getStatus())
                    .userId(seatDto.getLockedByUser())
                    .lockExpiry(seatDto.getLockExpiry())
                    .timestamp(System.currentTimeMillis())
                    .build();
            
            String channel = SEAT_UPDATE_CHANNEL + ":" + showId;
            redisTemplate.convertAndSend(channel, message);
            
            log.debug("Published seat update to Redis: show={}, seat={}, status={}", 
                     showId, seatDto.getSeatId(), seatDto.getStatus());
            
        } catch (Exception e) {
            log.error("Failed to publish seat update to Redis", e);
        }
    }
    
    /**
     * Publish multiple seat updates (for bulk operations)
     */
    public void publishBulkSeatUpdate(Long showId, java.util.List<SeatDto> seats) {
        seats.forEach(seat -> publishSeatUpdate(showId, seat));
    }
    
    /**
     * Message format for seat updates
     */
    @lombok.Data
    @lombok.Builder
    public static class SeatUpdateMessage {
        private Long showId;
        private Long seatId;
        private String status;
        private String userId;
        private java.time.LocalDateTime lockExpiry;
        private Long timestamp;
    }
}
