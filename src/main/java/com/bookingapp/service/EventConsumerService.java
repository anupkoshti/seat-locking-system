package com.bookingapp.service;

import com.bookingapp.events.BookingEvent;
import com.bookingapp.events.PaymentEvent;
import com.bookingapp.events.SeatEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

/**
 * Event Consumer Service - Handles Kafka events
 * 
 * This demonstrates event-driven architecture
 * Events trigger:
 * 1. Notifications
 * 2. Analytics
 * 3. Audit logging
 * 
 * Note: Real-time updates now handled by WebSocket + Redis Pub/Sub
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EventConsumerService {
    
    private final NotificationService notificationService;
    
    /**
     * Handle seat events
     * Sends real-time updates to frontend
     */
    @KafkaListener(topics = "seat-events", groupId = "booking-service")
    public void handleSeatEvent(SeatEvent event) {
        log.info("Processing seat event: type={}, showId={}, seatId={}, userId={} [correlation: {}]",
                event.getEventType(), event.getShowId(), event.getSeatId(), 
                event.getUserId(), event.getCorrelationId());
        
        try {
            // Real-time updates now handled by WebSocket + Redis Pub/Sub
            // This is for async processing, notifications, analytics
            
            // Handle specific event types
            switch (event.getEventType()) {
                case "SEAT_LOCKED":
                    handleSeatLocked(event);
                    break;
                case "SEAT_RELEASED":
                    handleSeatReleased(event);
                    break;
                case "LOCK_EXPIRED":
                    handleLockExpired(event);
                    break;
                default:
                    log.warn("Unknown seat event type: {}", event.getEventType());
            }
            
        } catch (Exception e) {
            log.error("Error processing seat event: {}", event, e);
        }
    }
    
    /**
     * Handle booking events
     */
    @KafkaListener(topics = "booking-events", groupId = "booking-service")
    public void handleBookingEvent(BookingEvent event) {
        log.info("Processing booking event: type={}, bookingId={}, userId={} [correlation: {}]",
                event.getEventType(), event.getBookingId(), event.getUserId(), 
                event.getCorrelationId());
        
        try {
            // Handle specific event types
            switch (event.getEventType()) {
                case "BOOKING_CONFIRMED":
                    handleBookingConfirmed(event);
                    break;
                case "BOOKING_EXPIRED":
                    handleBookingExpired(event);
                    break;
                default:
                    log.warn("Unknown booking event type: {}", event.getEventType());
            }
            
        } catch (Exception e) {
            log.error("Error processing booking event: {}", event, e);
        }
    }
    
    /**
     * Handle payment events
     */
    @KafkaListener(topics = "payment-events", groupId = "booking-service")
    public void handlePaymentEvent(PaymentEvent event) {
        log.info("Processing payment event: type={}, paymentId={}, status={} [correlation: {}]",
                event.getEventType(), event.getPaymentId(), event.getStatus(), 
                event.getCorrelationId());
        
        try {
            // Handle specific event types
            switch (event.getEventType()) {
                case "PAYMENT_SUCCESS":
                    handlePaymentSuccess(event);
                    break;
                case "PAYMENT_FAILED":
                    handlePaymentFailed(event);
                    break;
                default:
                    log.warn("Unknown payment event type: {}", event.getEventType());
            }
            
        } catch (Exception e) {
            log.error("Error processing payment event: {}", event, e);
        }
    }
    
    private void handleSeatLocked(SeatEvent event) {
        // Could trigger analytics, user notifications, etc.
        log.debug("Seat locked: showId={}, seatId={}", event.getShowId(), event.getSeatId());
    }
    
    private void handleSeatReleased(SeatEvent event) {
        // Notify waiting users, update analytics
        log.debug("Seat released: showId={}, seatId={}", event.getShowId(), event.getSeatId());
    }
    
    private void handleLockExpired(SeatEvent event) {
        // Send timeout notification to user
        notificationService.sendLockExpiredNotification(event.getUserId(), event.getShowId(), event.getSeatId());
    }
    
    private void handleBookingConfirmed(BookingEvent event) {
        // Send booking confirmation
        notificationService.sendBookingConfirmation(
                event.getUserId(), 
                event.getBookingReference(), 
                event.getTotalAmount()
        );
    }
    
    private void handleBookingExpired(BookingEvent event) {
        // Send booking expiry notification
        notificationService.sendBookingExpiredNotification(event.getUserId(), event.getBookingId());
    }
    
    private void handlePaymentSuccess(PaymentEvent event) {
        // Send payment success notification
        notificationService.sendPaymentSuccessNotification(
                event.getUserId(), 
                event.getPaymentId(), 
                event.getAmount()
        );
    }
    
    private void handlePaymentFailed(PaymentEvent event) {
        // Send payment failure notification
        notificationService.sendPaymentFailedNotification(
                event.getUserId(), 
                event.getPaymentId(), 
                event.getFailureReason()
        );
    }
}