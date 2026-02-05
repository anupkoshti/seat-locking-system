package com.bookingapp.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PaymentRequest {
    
    @NotBlank(message = "Payment ID is required")
    private String paymentId;
    
    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;
    
    // Will be set from authenticated user
    private String userId;
    
    // Payment method details (simplified for demo)
    @NotBlank(message = "Payment method is required")
    private String paymentMethod; // CARD, UPI, WALLET, etc.
    
    private String cardNumber;
    private String cardExpiry;
    private String cardCvv;
    private String upiId;
}