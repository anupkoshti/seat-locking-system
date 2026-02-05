package com.bookingapp.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Notification Service - Handles user notifications
 * 
 * In real world, this would integrate with:
 * - Email services (SendGrid, AWS SES)
 * - SMS services (Twilio, AWS SNS)
 * - Push notification services (Firebase, OneSignal)
 * - In-app notifications
 * 
 * For demo, we log and publish to Kafka
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NotificationService {
    
    private final KafkaTemplate<String, Object> kafkaTemplate;
    
    public void sendLockExpiredNotification(String userId, Long showId, Long seatId) {
        log.info("Sending lock expired notification to user {}: show={}, seat={}", 
                userId, showId, seatId);
        
        Map<String, Object> notification = createNotification(
                userId,
                "LOCK_EXPIRED",
                "Seat Lock Expired",
                String.format("Your seat lock for show %d has expired. Please select seats again.", showId)
        );
        
        kafkaTemplate.send("notification-events", notification);
    }
    
    public void sendBookingConfirmation(String userId, String bookingReference, BigDecimal amount) {
        log.info("Sending booking confirmation to user {}: reference={}, amount={}", 
                userId, bookingReference, amount);
        
        Map<String, Object> notification = createNotification(
                userId,
                "BOOKING_CONFIRMED",
                "Booking Confirmed",
                String.format("Your booking %s has been confirmed. Amount: ₹%.2f", 
                        bookingReference, amount)
        );
        
        kafkaTemplate.send("notification-events", notification);
    }
    
    public void sendBookingExpiredNotification(String userId, Long bookingId) {
        log.info("Sending booking expired notification to user {}: bookingId={}", userId, bookingId);
        
        Map<String, Object> notification = createNotification(
                userId,
                "BOOKING_EXPIRED",
                "Booking Expired",
                String.format("Your booking %d has expired due to payment timeout.", bookingId)
        );
        
        kafkaTemplate.send("notification-events", notification);
    }
    
    public void sendPaymentSuccessNotification(String userId, String paymentId, BigDecimal amount) {
        log.info("Sending payment success notification to user {}: paymentId={}, amount={}", 
                userId, paymentId, amount);
        
        Map<String, Object> notification = createNotification(
                userId,
                "PAYMENT_SUCCESS",
                "Payment Successful",
                String.format("Your payment of ₹%.2f has been processed successfully. Payment ID: %s", 
                        amount, paymentId)
        );
        
        kafkaTemplate.send("notification-events", notification);
    }
    
    public void sendPaymentFailedNotification(String userId, String paymentId, String reason) {
        log.info("Sending payment failed notification to user {}: paymentId={}, reason={}", 
                userId, paymentId, reason);
        
        Map<String, Object> notification = createNotification(
                userId,
                "PAYMENT_FAILED",
                "Payment Failed",
                String.format("Your payment failed: %s. Payment ID: %s. Please try again.", 
                        reason, paymentId)
        );
        
        kafkaTemplate.send("notification-events", notification);
    }
    
    private Map<String, Object> createNotification(String userId, String type, String title, String message) {
        Map<String, Object> notification = new HashMap<>();
        notification.put("userId", userId);
        notification.put("type", type);
        notification.put("title", title);
        notification.put("message", message);
        notification.put("timestamp", LocalDateTime.now());
        notification.put("read", false);
        return notification;
    }
}