package com.bookingapp.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.time.LocalDateTime;

/**
 * Core entity for seat locking mechanism
 * This is where the magic happens for handling concurrent bookings
 */
@Entity
@Table(name = "seat_bookings", 
       uniqueConstraints = @UniqueConstraint(columnNames = {"show_id", "seat_id"}),
       indexes = {
           @Index(name = "idx_seat_bookings_show_status", columnList = "show_id, status"),
           @Index(name = "idx_seat_bookings_lock_expiry", columnList = "lock_expiry")
       })
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SeatBooking {
    
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "show_id", nullable = false)
    private Show show;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "seat_id", nullable = false)
    private Seat seat;
    
    @Column(name = "user_id", nullable = false)
    private String userId;
    
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status = BookingStatus.AVAILABLE;
    
    /**
     * Critical field for seat locking
     * When status = LOCKED, this determines when the lock expires
     */
    @Column(name = "lock_expiry")
    private LocalDateTime lockExpiry;
    
    @Column(name = "booking_time")
    private LocalDateTime bookingTime;
    
    @Column(name = "payment_id")
    private String paymentId;
    
    /**
     * Version field for optimistic locking
     * Prevents race conditions during updates
     */
    @Version
    private Integer version = 0;
    
    @Column(name = "created_at")
    private LocalDateTime createdAt;
    
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
    
    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }
    
    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
    
    /**
     * Check if the seat lock has expired
     */
    public boolean isLockExpired() {
        return status == BookingStatus.LOCKED && 
               lockExpiry != null && 
               LocalDateTime.now().isAfter(lockExpiry);
    }
    
    /**
     * Check if seat is available for booking
     */
    public boolean isAvailable() {
        return status == BookingStatus.AVAILABLE || isLockExpired();
    }
    
    public enum BookingStatus {
        AVAILABLE,  // Seat is free to book
        LOCKED,     // Seat is temporarily locked (2 min timer)
        BOOKED,     // Seat is permanently booked
        EXPIRED     // Lock expired, will be cleaned up
    }
}