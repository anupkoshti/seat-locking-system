package com.bookingapp.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BookingResponse {
    
    private boolean success;
    private String message;
    private Long bookingId;
    private String bookingReference;
    private BigDecimal totalAmount;
    private String paymentId;
    private LocalDateTime paymentExpiry;
    private List<SeatDto> bookedSeats;
    private String correlationId;
    
    public static BookingResponse success(Long bookingId, String bookingReference, 
                                        BigDecimal totalAmount, String paymentId,
                                        LocalDateTime paymentExpiry, List<SeatDto> bookedSeats,
                                        String correlationId) {
        return BookingResponse.builder()
                .success(true)
                .message("Booking created successfully")
                .bookingId(bookingId)
                .bookingReference(bookingReference)
                .totalAmount(totalAmount)
                .paymentId(paymentId)
                .paymentExpiry(paymentExpiry)
                .bookedSeats(bookedSeats)
                .correlationId(correlationId)
                .build();
    }
    
    public static BookingResponse failure(String message) {
        return BookingResponse.builder()
                .success(false)
                .message(message)
                .build();
    }
}