package com.bookingapp.dto;

import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentResponse {
    
    private boolean success;
    private String message;
    private String paymentId;
    private String bookingReference;
    private String transactionId;
    private String correlationId;
    
    public static PaymentResponse success(String paymentId, String bookingReference, String correlationId) {
        return PaymentResponse.builder()
                .success(true)
                .message("Payment processed successfully")
                .paymentId(paymentId)
                .bookingReference(bookingReference)
                .correlationId(correlationId)
                .build();
    }
    
    public static PaymentResponse failure(String message, String correlationId) {
        return PaymentResponse.builder()
                .success(false)
                .message(message)
                .correlationId(correlationId)
                .build();
    }
}