package com.bookingapp.controller;

import com.bookingapp.dto.*;
import com.bookingapp.security.UserPrincipal;
import com.bookingapp.service.SeatLockingService;
import com.bookingapp.service.SeatService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * THE MAIN CONTROLLER - Seat Operations
 * This is where the magic happens for users
 * 
 * Key endpoints:
 * 1. GET /seats/{showId} - Get seat map
 * 2. POST /seats/lock - Lock a seat (THE CRITICAL ENDPOINT)
 * 3. DELETE /seats/lock - Release a seat
 */
@RestController
@RequestMapping("/api/seats")
@RequiredArgsConstructor
@Validated
@Slf4j
@CrossOrigin(origins = "*") // For frontend integration
public class SeatController {
    
    private final SeatLockingService seatLockingService;
    private final SeatService seatService;
    
    @Value("${booking.seat-lock-duration-minutes:2}")
    private int lockDurationMinutes;
    
    /**
     * Get seat map for a show
     * Shows real-time seat availability
     */
    @GetMapping("/{showId}")
    public ResponseEntity<List<SeatDto>> getSeatMap(@PathVariable Long showId) {
        log.info("Fetching seat map for show {}", showId);
        
        try {
            List<SeatDto> seats = seatService.getSeatMapForShow(showId);
            return ResponseEntity.ok(seats);
        } catch (Exception e) {
            log.error("Error fetching seat map for show {}", showId, e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * 🔥 THE CRITICAL ENDPOINT - Lock seats
     * This is where we demonstrate concurrency handling
     * 
     * What happens:
     * 1. Pessimistic lock on database row
     * 2. Check availability
     * 3. Lock seats with 2-minute expiry
     * 4. Return lock details to frontend
     */
    @PostMapping("/lock")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<SeatLockResponse> lockSeats(@Valid @RequestBody SeatLockRequest request, 
                                                    Authentication authentication) {
        // Get authenticated user
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        String userId = userPrincipal.getUsername();
        
        log.info("Lock request: showId={}, seatIds={}, userId={}", 
                request.getShowId(), request.getSeatIds(), userId);
        
        try {
            // Lock all seats
            boolean allLocked = true;
            LocalDateTime lockExpiry = null;
            
            for (Long seatId : request.getSeatIds()) {
                SeatLockingService.LockResult result = seatLockingService.lockSeat(
                        request.getShowId(), 
                        seatId, 
                        userId
                );
                
                if (!result.isSuccess()) {
                    allLocked = false;
                    SeatLockResponse response = SeatLockResponse.failure(result.getMessage());
                    log.warn("Seat lock failed: {}", response);
                    return ResponseEntity.badRequest().body(response);
                }
                
                if (lockExpiry == null) {
                    lockExpiry = result.getLockExpiry();
                }
            }
            
            if (allLocked && lockExpiry != null) {
                int lockDurationSeconds = (int) Duration.between(
                        LocalDateTime.now(), 
                        lockExpiry
                ).getSeconds();
                
                SeatLockResponse response = SeatLockResponse.success(
                        null, // No single seat booking ID for multiple seats
                        lockExpiry,
                        "MULTI-" + System.currentTimeMillis(),
                        lockDurationSeconds
                );
                
                log.info("Seats locked successfully: {}", response);
                return ResponseEntity.ok(response);
            } else {
                SeatLockResponse response = SeatLockResponse.failure("Failed to lock all seats");
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            log.error("Error locking seats", e);
            return ResponseEntity.internalServerError()
                    .body(SeatLockResponse.failure("System error occurred"));
        }
    }
    
    /**
     * Release a locked seat
     * User can cancel their selection
     */
    @DeleteMapping("/lock")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<ApiResponse> releaseSeat(@RequestParam Long showId,
                                                  @RequestParam Long seatId,
                                                  Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        String userId = userPrincipal.getUsername();
        
        log.info("Release request: showId={}, seatId={}, userId={}", showId, seatId, userId);
        
        try {
            boolean released = seatLockingService.releaseSeat(showId, seatId, userId);
            
            if (released) {
                return ResponseEntity.ok(ApiResponse.success("Seat released successfully"));
            } else {
                return ResponseEntity.badRequest()
                        .body(ApiResponse.error("Failed to release seat"));
            }
            
        } catch (Exception e) {
            log.error("Error releasing seat", e);
            return ResponseEntity.internalServerError()
                    .body(ApiResponse.error("System error occurred"));
        }
    }
    
    /**
     * Get user's currently locked seats
     * For showing countdown timers
     */
    @GetMapping("/locked")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<List<SeatDto>> getUserLockedSeats(Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        String userId = userPrincipal.getUsername();
        
        log.info("Fetching locked seats for user {}", userId);
        
        try {
            List<SeatDto> lockedSeats = seatService.getUserLockedSeats(userId);
            return ResponseEntity.ok(lockedSeats);
        } catch (Exception e) {
            log.error("Error fetching locked seats for user {}", userId, e);
            return ResponseEntity.internalServerError().build();
        }
    }
}