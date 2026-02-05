package com.bookingapp.controller;

import com.bookingapp.dto.BookingRequest;
import com.bookingapp.dto.BookingResponse;
import com.bookingapp.entity.Booking;
import com.bookingapp.security.UserPrincipal;
import com.bookingapp.service.BookingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;

/**
 * Booking Controller - Handles booking operations
 * 
 * Key endpoints:
 * 1. POST /bookings - Create booking from locked seats
 * 2. GET /bookings/{id} - Get booking details
 * 3. GET /bookings/user/{userId} - Get user's bookings
 */
@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
@Validated
@Slf4j
@CrossOrigin(origins = "*")
public class BookingController {
    
    private final BookingService bookingService;
    
    /**
     * Create booking from locked seats
     * This is the second step after seat locking
     */
    @PostMapping
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<BookingResponse> createBooking(@Valid @RequestBody BookingRequest request,
                                                        Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        String userId = userPrincipal.getUsername();
        
        // Set authenticated user info
        request.setUserId(userId);
        request.setUserEmail(userPrincipal.getEmail());
        request.setUserName(userPrincipal.getFullName());
        
        log.info("Creating booking for user {} with {} seats", 
                userId, request.getSeatIds().size());
        
        try {
            BookingResponse response = bookingService.createBooking(request);
            
            if (response.isSuccess()) {
                log.info("Booking created successfully: {}", response.getBookingReference());
                return ResponseEntity.ok(response);
            } else {
                log.warn("Booking creation failed: {}", response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            log.error("Error creating booking", e);
            return ResponseEntity.internalServerError()
                    .body(BookingResponse.failure("System error occurred"));
        }
    }
    
    /**
     * Get booking details
     */
    @GetMapping("/{bookingId}")
    public ResponseEntity<Booking> getBooking(@PathVariable Long bookingId) {
        log.info("Fetching booking details for ID {}", bookingId);
        
        try {
            Optional<Booking> booking = bookingService.getBooking(bookingId);
            
            if (booking.isPresent()) {
                return ResponseEntity.ok(booking.get());
            } else {
                return ResponseEntity.notFound().build();
            }
            
        } catch (Exception e) {
            log.error("Error fetching booking {}", bookingId, e);
            return ResponseEntity.internalServerError().build();
        }
    }
    
    /**
     * Get user's booking history
     */
    @GetMapping("/my-bookings")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<List<Booking>> getUserBookings(Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        String userId = userPrincipal.getUsername();
        
        log.info("Fetching bookings for user {}", userId);
        
        try {
            List<Booking> bookings = bookingService.getUserBookings(userId);
            return ResponseEntity.ok(bookings);
            
        } catch (Exception e) {
            log.error("Error fetching bookings for user {}", userId, e);
            return ResponseEntity.internalServerError().build();
        }
    }
}