package com.bookingapp.service;

import com.bookingapp.entity.SeatBooking;
import com.bookingapp.events.SeatEvent;
import com.bookingapp.repository.SeatBookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * THE CORE SERVICE - Seat Locking Mechanism
 * This is what makes our system handle concurrency like a pro
 * 
 * Key concepts demonstrated:
 * 1. Pessimistic locking (SELECT FOR UPDATE)
 * 2. Lock expiration handling
 * 3. Race condition prevention
 * 4. Event-driven architecture with Kafka
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SeatLockingService {
    
    private final SeatBookingRepository seatBookingRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final RedisPubSubService redisPubSubService;
    
    @Value("${booking.seat-lock-duration-minutes:10}")
    private int lockDurationMinutes;
    
    /**
     * CRITICAL METHOD: Lock a seat for booking
     * This is where we prevent race conditions
     * 
     * Flow:
     * 1. Use pessimistic lock (SELECT FOR UPDATE)
     * 2. Check if seat is available
     * 3. Lock the seat with expiry
     * 4. Publish event to Kafka
     */
    @Transactional
    public LockResult lockSeat(Long showId, Long seatId, String userId) {
        String correlationId = UUID.randomUUID().toString();
        
        log.info("Attempting to lock seat {} for show {} by user {} [correlation: {}]", 
                seatId, showId, userId, correlationId);
        
        try {
            // PESSIMISTIC LOCK - This is the magic!
            // Only one transaction can hold this lock at a time
            Optional<SeatBooking> seatBookingOpt = seatBookingRepository
                    .findByShowIdAndSeatIdWithLock(showId, seatId);
            
            if (seatBookingOpt.isEmpty()) {
                log.error("Seat booking not found for show {} seat {}", showId, seatId);
                return LockResult.failure("Seat not found");
            }
            
            SeatBooking seatBooking = seatBookingOpt.get();
            
            // Check if seat is available (including expired locks)
            if (!isAvailableForLocking(seatBooking)) {
                log.warn("Seat {} for show {} is not available. Current status: {}, user: {}", 
                        seatId, showId, seatBooking.getStatus(), seatBooking.getUserId());
                return LockResult.failure("Seat not available");
            }
            
            // Lock the seat
            LocalDateTime lockExpiry = LocalDateTime.now().plusMinutes(lockDurationMinutes);
            seatBooking.setStatus(SeatBooking.BookingStatus.LOCKED);
            seatBooking.setUserId(userId);
            seatBooking.setLockExpiry(lockExpiry);
            
            seatBookingRepository.save(seatBooking);
            
            // Publish event for async processing (Kafka)
            SeatEvent event = SeatEvent.seatLocked(showId, seatId, userId, correlationId);
            kafkaTemplate.send("seat-events", event);
            
            // Publish to Redis for real-time WebSocket updates
            com.bookingapp.dto.SeatDto seatDto = com.bookingapp.dto.SeatDto.fromSeatBooking(seatBooking);
            redisPubSubService.publishSeatUpdate(showId, seatDto);
            
            log.info("Successfully locked seat {} for show {} by user {} until {} [correlation: {}]", 
                    seatId, showId, userId, lockExpiry, correlationId);
            
            return LockResult.success(seatBooking.getId(), lockExpiry, correlationId);
            
        } catch (Exception e) {
            log.error("Failed to lock seat {} for show {} by user {} [correlation: {}]", 
                     seatId, showId, userId, correlationId, e);
            return LockResult.failure("System error: " + e.getMessage());
        }
    }
    
    /**
     * Release a locked seat (user cancelled or timeout)
     */
    @Transactional
    public boolean releaseSeat(Long showId, Long seatId, String userId) {
        String correlationId = UUID.randomUUID().toString();
        
        try {
            Optional<SeatBooking> seatBookingOpt = seatBookingRepository
                    .findByShowIdAndSeatIdWithLock(showId, seatId);
            
            if (seatBookingOpt.isEmpty()) {
                return false;
            }
            
            SeatBooking seatBooking = seatBookingOpt.get();
            
            // Only the user who locked it can release it (or system cleanup)
            if (!seatBooking.getUserId().equals(userId) && !userId.equals("system")) {
                log.warn("User {} attempted to release seat {} locked by {}", 
                        userId, seatId, seatBooking.getUserId());
                return false;
            }
            
            if (seatBooking.getStatus() == SeatBooking.BookingStatus.LOCKED) {
                seatBooking.setStatus(SeatBooking.BookingStatus.AVAILABLE);
                seatBooking.setUserId("system");
                seatBooking.setLockExpiry(null);
                
                seatBookingRepository.save(seatBooking);
                
                // Publish release event (Kafka)
                SeatEvent event = SeatEvent.seatReleased(showId, seatId, userId, correlationId);
                kafkaTemplate.send("seat-events", event);
                
                // Publish to Redis for real-time updates
                com.bookingapp.dto.SeatDto seatDto = com.bookingapp.dto.SeatDto.fromSeatBooking(seatBooking);
                redisPubSubService.publishSeatUpdate(showId, seatDto);
                
                log.info("Released seat {} for show {} by user {}", seatId, showId, userId);
                return true;
            }
            
            return false;
            
        } catch (Exception e) {
            log.error("Failed to release seat {} for show {} by user {}", seatId, showId, userId, e);
            return false;
        }
    }
    
    /**
     * SCHEDULED CLEANUP - Critical for system health
     * Runs every 30 seconds to clean up expired locks
     * Prevents deadlocks and frees up seats
     */
    @Scheduled(fixedDelayString = "${booking.cleanup-expired-locks-interval:30000}")
    @Transactional
    public void cleanupExpiredLocks() {
        LocalDateTime now = LocalDateTime.now();
        
        try {
            // Find expired locks first (for event publishing)
            List<SeatBooking> expiredLocks = seatBookingRepository.findExpiredLocks(now);
            
            if (!expiredLocks.isEmpty()) {
                log.info("Found {} expired locks to cleanup", expiredLocks.size());
                
                // Publish events for each expired lock
                for (SeatBooking expiredLock : expiredLocks) {
                    SeatEvent event = SeatEvent.lockExpired(
                            expiredLock.getShow().getId(),
                            expiredLock.getSeat().getId(),
                            expiredLock.getUserId(),
                            UUID.randomUUID().toString()
                    );
                    kafkaTemplate.send("seat-events", event);
                }
                
                // Bulk update expired locks
                int updatedCount = seatBookingRepository.releaseExpiredLocks(now);
                log.info("Cleaned up {} expired seat locks", updatedCount);
            }
            
        } catch (Exception e) {
            log.error("Error during expired lock cleanup", e);
        }
    }
    
    /**
     * Check if seat is available for locking
     */
    private boolean isAvailableForLocking(SeatBooking seatBooking) {
        return seatBooking.getStatus() == SeatBooking.BookingStatus.AVAILABLE ||
               (seatBooking.getStatus() == SeatBooking.BookingStatus.LOCKED && 
                seatBooking.isLockExpired());
    }
    
    /**
     * Result class for lock operations
     */
    public static class LockResult {
        private final boolean success;
        private final String message;
        private final Long seatBookingId;
        private final LocalDateTime lockExpiry;
        private final String correlationId;
        
        private LockResult(boolean success, String message, Long seatBookingId, 
                          LocalDateTime lockExpiry, String correlationId) {
            this.success = success;
            this.message = message;
            this.seatBookingId = seatBookingId;
            this.lockExpiry = lockExpiry;
            this.correlationId = correlationId;
        }
        
        public static LockResult success(Long seatBookingId, LocalDateTime lockExpiry, String correlationId) {
            return new LockResult(true, "Seat locked successfully", seatBookingId, lockExpiry, correlationId);
        }
        
        public static LockResult failure(String message) {
            return new LockResult(false, message, null, null, null);
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public Long getSeatBookingId() { return seatBookingId; }
        public LocalDateTime getLockExpiry() { return lockExpiry; }
        public String getCorrelationId() { return correlationId; }
    }
}