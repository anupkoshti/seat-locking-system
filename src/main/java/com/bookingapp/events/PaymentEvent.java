package com.bookingapp.events;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentEvent {
    
    private String eventId;
    private String eventType;
    private String paymentId;
    private Long bookingId;
    private String userId;
    private BigDecimal amount;
    private String status; // SUCCESS, FAILED, PENDING
    private String failureReason;
    private LocalDateTime timestamp;
    private String correlationId;
    
    public static PaymentEvent paymentSuccess(String paymentId, Long bookingId, String userId, 
                                            BigDecimal amount, String correlationId) {
        return PaymentEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType("PAYMENT_SUCCESS")
                .paymentId(paymentId)
                .bookingId(bookingId)
                .userId(userId)
                .amount(amount)
                .status("SUCCESS")
                .correlationId(correlationId)
                .timestamp(LocalDateTime.now())
                .build();
    }
    
    public static PaymentEvent paymentFailed(String paymentId, Long bookingId, String userId, 
                                           BigDecimal amount, String failureReason, String correlationId) {
        return PaymentEvent.builder()
                .eventId(java.util.UUID.randomUUID().toString())
                .eventType("PAYMENT_FAILED")
                .paymentId(paymentId)
                .bookingId(bookingId)
                .userId(userId)
                .amount(amount)
                .status("FAILED")
                .failureReason(failureReason)
                .correlationId(correlationId)
                .timestamp(LocalDateTime.now())
                .build();
    }
}