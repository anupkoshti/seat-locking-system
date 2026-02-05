package com.bookingapp.service;

import com.bookingapp.dto.PaymentRequest;
import com.bookingapp.dto.PaymentResponse;
import com.bookingapp.entity.Booking;
import com.bookingapp.events.PaymentEvent;
import com.bookingapp.repository.BookingRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Random;
import java.util.UUID;

/**
 * Payment Service - Simulates payment processing
 * 
 * In real world, this would integrate with:
 * - Stripe, PayPal, Razorpay, etc.
 * - Bank APIs
 * - Wallet services
 * 
 * For demo, we simulate success/failure scenarios
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {
    
    private final BookingRepository bookingRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final Random random = new Random();
    
    /**
     * Process payment (simulation)
     * 90% success rate for demo purposes
     */
    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        String correlationId = UUID.randomUUID().toString();
        
        log.info("Processing payment: paymentId={}, amount={} [correlation: {}]", 
                request.getPaymentId(), request.getAmount(), correlationId);
        
        try {
            // Find booking
            Optional<Booking> bookingOpt = bookingRepository.findByPaymentId(request.getPaymentId());
            if (bookingOpt.isEmpty()) {
                return PaymentResponse.failure("Booking not found", correlationId);
            }
            
            Booking booking = bookingOpt.get();
            
            // Validate booking status
            if (booking.getStatus() != Booking.BookingStatus.PENDING) {
                return PaymentResponse.failure("Booking is not pending payment", correlationId);
            }
            
            // Simulate payment processing delay
            try {
                Thread.sleep(1000 + random.nextInt(2000)); // 1-3 seconds
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            
            // Simulate payment result (90% success rate)
            boolean paymentSuccess = random.nextDouble() < 0.9;
            
            if (paymentSuccess) {
                // Payment successful
                booking.setStatus(Booking.BookingStatus.CONFIRMED);
                bookingRepository.save(booking);
                
                // Publish success event
                PaymentEvent event = PaymentEvent.paymentSuccess(
                        request.getPaymentId(),
                        booking.getId(),
                        booking.getUserId(),
                        request.getAmount(),
                        correlationId
                );
                kafkaTemplate.send("payment-events", event);
                
                log.info("Payment successful: paymentId={}, bookingId={} [correlation: {}]", 
                        request.getPaymentId(), booking.getId(), correlationId);
                
                return PaymentResponse.success(
                        request.getPaymentId(),
                        booking.getBookingReference(),
                        correlationId
                );
                
            } else {
                // Payment failed
                String failureReason = getRandomFailureReason();
                
                // Keep booking as PENDING for retry
                // In real world, you might have retry limits
                
                // Publish failure event
                PaymentEvent event = PaymentEvent.paymentFailed(
                        request.getPaymentId(),
                        booking.getId(),
                        booking.getUserId(),
                        request.getAmount(),
                        failureReason,
                        correlationId
                );
                kafkaTemplate.send("payment-events", event);
                
                log.warn("Payment failed: paymentId={}, reason={} [correlation: {}]", 
                        request.getPaymentId(), failureReason, correlationId);
                
                return PaymentResponse.failure(failureReason, correlationId);
            }
            
        } catch (Exception e) {
            log.error("Payment processing error: paymentId={} [correlation: {}]", 
                     request.getPaymentId(), correlationId, e);
            
            return PaymentResponse.failure("Payment system error", correlationId);
        }
    }
    
    /**
     * Get payment status
     */
    @Transactional(readOnly = true)
    public PaymentResponse getPaymentStatus(String paymentId) {
        Optional<Booking> bookingOpt = bookingRepository.findByPaymentId(paymentId);
        
        if (bookingOpt.isEmpty()) {
            return PaymentResponse.failure("Payment not found", null);
        }
        
        Booking booking = bookingOpt.get();
        String status = booking.getStatus().name();
        
        return PaymentResponse.builder()
                .success(booking.getStatus() == Booking.BookingStatus.CONFIRMED)
                .message("Payment status: " + status)
                .paymentId(paymentId)
                .bookingReference(booking.getBookingReference())
                .build();
    }
    
    private String getRandomFailureReason() {
        String[] reasons = {
                "Insufficient funds",
                "Card declined",
                "Network timeout",
                "Invalid card details",
                "Bank server error",
                "Transaction limit exceeded"
        };
        return reasons[random.nextInt(reasons.length)];
    }
}