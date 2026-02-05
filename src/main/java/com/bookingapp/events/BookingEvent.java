package com.bookingapp.events;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class BookingEvent {
    
    private String eventId;
    private String eventType;
    private Long bookingId;
    private String userId;
    private Long showId;
    private List<Long> seatIds;
    private BigDecimal totalAmount;
    private String paymentId;
    private String bookingReference;
    private LocalDateTime timestamp;
    private String correlationId;
    
    public static BookingEvent bookingConfirmed(Long bookingId, String userId, Long showId, 
                                              List<Long> seatIds, BigDecimal totalAmount, 
                                              String paymentId, String bookingReference, 
                                              String correlationId) {
        return BookingEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType("BOOKING_CONFIRMED")
                .bookingId(bookingId)
                .userId(userId)
                .showId(showId)
                .seatIds(seatIds)
                .totalAmount(totalAmount)
                .paymentId(paymentId)
                .bookingReference(bookingReference)
                .correlationId(correlationId)
                .timestamp(LocalDateTime.now())
                .build();
    }
    
    public static BookingEvent bookingExpired(Long bookingId, String userId, Long showId, 
                                            List<Long> seatIds, String correlationId) {
        return BookingEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType("BOOKING_EXPIRED")
                .bookingId(bookingId)
                .userId(userId)
                .showId(showId)
                .seatIds(seatIds)
                .correlationId(correlationId)
                .timestamp(LocalDateTime.now())
                .build();
    }
}