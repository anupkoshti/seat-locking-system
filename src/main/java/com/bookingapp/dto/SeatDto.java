package com.bookingapp.dto;

import com.bookingapp.entity.Seat;
import com.bookingapp.entity.SeatBooking;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SeatDto {
    
    private Long seatId;
    private String rowNumber;
    private Integer seatNumber;
    private String seatType;
    private String status; // AVAILABLE, LOCKED, BOOKED
    private String lockedByUser;
    private LocalDateTime lockExpiry;
    private boolean isExpired;
    
    public static SeatDto fromSeatBooking(SeatBooking seatBooking) {
        Seat seat = seatBooking.getSeat();
        
        return SeatDto.builder()
                .seatId(seat.getId())
                .rowNumber(seat.getRowNumber())
                .seatNumber(seat.getSeatNumber())
                .seatType(seat.getSeatType().name())
                .status(seatBooking.getStatus().name())
                .lockedByUser(seatBooking.getUserId())
                .lockExpiry(seatBooking.getLockExpiry())
                .isExpired(seatBooking.isLockExpired())
                .build();
    }
}