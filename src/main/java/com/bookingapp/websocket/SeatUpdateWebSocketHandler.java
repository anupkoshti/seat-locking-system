package com.bookingapp.websocket;

import com.bookingapp.service.RedisPubSubService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.Message;
import org.springframework.data.redis.connection.MessageListener;
import org.springframework.data.redis.listener.PatternTopic;
import org.springframework.data.redis.listener.RedisMessageListenerContainer;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * WebSocket Handler for Real-Time Seat Updates
 * 
 * Architecture:
 * 1. Clients connect via WebSocket and subscribe to show
 * 2. Handler subscribes to Redis channel for that show
 * 3. When seat is locked, Redis publishes update
 * 4. Handler receives and broadcasts to all subscribed clients
 * 5. Clients update UI instantly (< 100ms latency)
 * 
 * This is how BookMyShow achieves real-time seat updates!
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SeatUpdateWebSocketHandler extends TextWebSocketHandler implements MessageListener {
    
    private final RedisMessageListenerContainer redisMessageListenerContainer;
    private final ObjectMapper objectMapper;
    
    // Map of showId -> Set of WebSocket sessions
    private final Map<Long, CopyOnWriteArraySet<WebSocketSession>> showSubscriptions = new ConcurrentHashMap<>();
    
    // Map of sessionId -> showId (for cleanup)
    private final Map<String, Long> sessionToShow = new ConcurrentHashMap<>();
    
    @PostConstruct
    public void init() {
        // Subscribe to all seat update channels
        redisMessageListenerContainer.addMessageListener(
                this,
                new PatternTopic("seat-updates:*")
        );
        log.info("WebSocket handler initialized and subscribed to Redis channels");
    }
    
    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("WebSocket connection established: {}", session.getId());
        
        // Send welcome message
        session.sendMessage(new TextMessage("{\"type\":\"connected\",\"message\":\"Connected to seat updates\"}"));
    }
    
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        try {
            // Parse subscription message
            Map<String, Object> payload = objectMapper.readValue(message.getPayload(), Map.class);
            String type = (String) payload.get("type");
            
            if ("subscribe".equals(type)) {
                Long showId = ((Number) payload.get("showId")).longValue();
                subscribeToShow(session, showId);
                
                log.info("Session {} subscribed to show {}", session.getId(), showId);
                
                // Send confirmation
                session.sendMessage(new TextMessage(
                        String.format("{\"type\":\"subscribed\",\"showId\":%d}", showId)
                ));
            } else if ("unsubscribe".equals(type)) {
                unsubscribeFromShow(session);
                
                log.info("Session {} unsubscribed", session.getId());
            }
            
        } catch (Exception e) {
            log.error("Error handling WebSocket message", e);
            session.sendMessage(new TextMessage("{\"type\":\"error\",\"message\":\"Invalid message format\"}"));
        }
    }
    
    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        log.info("WebSocket connection closed: {} with status {}", session.getId(), status);
        unsubscribeFromShow(session);
    }
    
    /**
     * Redis MessageListener callback
     * Called when a message is published to seat-updates:* channel
     */
    @Override
    public void onMessage(Message message, byte[] pattern) {
        try {
            // Extract showId from channel name (seat-updates:123)
            String channel = new String(message.getChannel());
            Long showId = Long.parseLong(channel.split(":")[1]);
            
            // Parse seat update message
            String messageBody = new String(message.getBody());
            
            // Broadcast to all sessions subscribed to this show
            CopyOnWriteArraySet<WebSocketSession> sessions = showSubscriptions.get(showId);
            if (sessions != null && !sessions.isEmpty()) {
                TextMessage wsMessage = new TextMessage(
                        String.format("{\"type\":\"seatUpdate\",\"data\":%s}", messageBody)
                );
                
                int sentCount = 0;
                for (WebSocketSession session : sessions) {
                    if (session.isOpen()) {
                        try {
                            session.sendMessage(wsMessage);
                            sentCount++;
                        } catch (IOException e) {
                            log.error("Failed to send message to session {}", session.getId(), e);
                            sessions.remove(session);
                        }
                    } else {
                        sessions.remove(session);
                    }
                }
                
                log.debug("Broadcasted seat update for show {} to {} clients", showId, sentCount);
            }
            
        } catch (Exception e) {
            log.error("Error processing Redis message", e);
        }
    }
    
    private void subscribeToShow(WebSocketSession session, Long showId) {
        // Remove from previous show if any
        unsubscribeFromShow(session);
        
        // Add to new show
        showSubscriptions.computeIfAbsent(showId, k -> new CopyOnWriteArraySet<>()).add(session);
        sessionToShow.put(session.getId(), showId);
    }
    
    private void unsubscribeFromShow(WebSocketSession session) {
        Long showId = sessionToShow.remove(session.getId());
        if (showId != null) {
            CopyOnWriteArraySet<WebSocketSession> sessions = showSubscriptions.get(showId);
            if (sessions != null) {
                sessions.remove(session);
                if (sessions.isEmpty()) {
                    showSubscriptions.remove(showId);
                }
            }
        }
    }
}
