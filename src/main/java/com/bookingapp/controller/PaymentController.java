package com.bookingapp.controller;

import com.bookingapp.dto.PaymentRequest;
import com.bookingapp.dto.PaymentResponse;
import com.bookingapp.security.UserPrincipal;
import com.bookingapp.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import jakarta.validation.Valid;

/**
 * Payment Controller - Handles payment processing
 * 
 * Key endpoints:
 * 1. POST /payments/process - Process payment
 * 2. GET /payments/{paymentId}/status - Get payment status
 */
@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Validated
@Slf4j
@CrossOrigin(origins = "*")
public class PaymentController {
    
    private final PaymentService paymentService;
    
    /**
     * Process payment for booking
     * This is the final step in the booking flow
     */
    @PostMapping("/process")
    @PreAuthorize("hasRole('USER')")
    public ResponseEntity<PaymentResponse> processPayment(@Valid @RequestBody PaymentRequest request,
                                                         Authentication authentication) {
        UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();
        String userId = userPrincipal.getUsername();
        
        // Set authenticated user
        request.setUserId(userId);
        
        log.info("Processing payment: paymentId={}, amount={}, method={}", 
                request.getPaymentId(), request.getAmount(), request.getPaymentMethod());
        
        try {
            PaymentResponse response = paymentService.processPayment(request);
            
            if (response.isSuccess()) {
                log.info("Payment successful: paymentId={}, booking={}", 
                        request.getPaymentId(), response.getBookingReference());
                return ResponseEntity.ok(response);
            } else {
                log.warn("Payment failed: paymentId={}, reason={}", 
                        request.getPaymentId(), response.getMessage());
                return ResponseEntity.badRequest().body(response);
            }
            
        } catch (Exception e) {
            log.error("Error processing payment: paymentId={}", request.getPaymentId(), e);
            return ResponseEntity.internalServerError()
                    .body(PaymentResponse.failure("Payment system error", null));
        }
    }
    
    /**
     * Get payment status
     */
    @GetMapping("/{paymentId}/status")
    public ResponseEntity<PaymentResponse> getPaymentStatus(@PathVariable String paymentId) {
        log.info("Fetching payment status for {}", paymentId);
        
        try {
            PaymentResponse response = paymentService.getPaymentStatus(paymentId);
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Error fetching payment status for {}", paymentId, e);
            return ResponseEntity.internalServerError()
                    .body(PaymentResponse.failure("System error", null));
        }
    }
}