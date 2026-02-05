package com.bookingapp.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

@Entity
@Table(name = "booking_seats")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingSeat {
    
    @EmbeddedId
    private BookingSeatId id;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("bookingId")
    @JoinColumn(name = "booking_id")
    @JsonIgnore
    private Booking booking;
    
    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("seatBookingId")
    @JoinColumn(name = "seat_booking_id")
    private SeatBooking seatBooking;
    
    @Embeddable
    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BookingSeatId {
        @Column(name = "booking_id")
        private Long bookingId;
        
        @Column(name = "seat_booking_id")
        private Long seatBookingId;
    }
}