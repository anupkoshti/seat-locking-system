# Complete Flow: What Happens When You Click "Proceed to Payment"

## Overview

When you click "Proceed to Payment", the system uses **4 technologies** working together:
1. **PostgreSQL** - Persistent storage (database)
2. **Kafka** - Event streaming (audit log)
3. **Redis** - Real-time messaging (pub/sub)
4. **WebSocket** - Live updates to browsers

---

## The Complete Flow (Step by Step)

### 🎬 PHASE 1: User Clicks "Proceed to Payment"

**Step 1: Frontend Navigation**
```
Location: seat-selection.component.ts
Action: User clicks "Proceed to Payment" button
```

```typescript
proceedToPayment(): void {
  // Navigate to payment page with seat data
  this.router.navigate(['/payment'], {
    state: {
      showId: 1,
      seatIds: [64, 65, 66],
      movieTitle: "Avengers: Endgame",
      totalAmount: 750
    }
  });
}
```

**What happens:**
- User is redirected to `/payment` page
- Seat data is passed via router state
- No API call yet!

---

### 🔒 PHASE 2: Payment Page Loads & Locks Seats

**Step 2: Payment Component Initializes**
```
Location: payment.component.ts
Action: ngOnInit() calls lockSeats()
```

```typescript
ngOnInit(): void {
  this.lockSeats(); // Lock seats immediately
}
```

**Step 3: Frontend Sends Lock Request**
```
HTTP Request:
POST http://localhost:8080/api/seats/lock
Headers: Authorization: Bearer <JWT_TOKEN>
Body: {
  "showId": 1,
  "seatIds": [64, 65, 66]
}
```

---

### 🎯 PHASE 3: Backend Receives Request

**Step 4: Spring Security Validates JWT**
```
Location: JwtAuthenticationFilter.java
Action: Validates JWT token, extracts user
```

```java
// Security filter chain
1. Extract JWT from Authorization header
2. Validate token signature
3. Extract username from token
4. Load user from database
5. Set authentication in SecurityContext
```

**Step 5: Controller Receives Request**
```
Location: SeatController.java
Method: lockSeats()
```

```java
@PostMapping("/lock")
public ResponseEntity<SeatLockResponse> lockSeats(
    @RequestBody SeatLockRequest request,
    Authentication authentication
) {
    String userId = authentication.getName(); // "akoshti2"
    
    // Call service to lock seats
    SeatLockResponse response = seatLockingService.lockSeats(
        request.getShowId(),
        request.getSeatIds(),
        userId
    );
    
    return ResponseEntity.ok(response);
}
```

---

### 💾 PHASE 4: Database Transaction (PostgreSQL)

**Step 6: Seat Locking Service - Database Operations**
```
Location: SeatLockingService.java
Method: lockSeats()
```

```java
@Transactional // ACID transaction starts here
public SeatLockResponse lockSeats(Long showId, List<Long> seatIds, String userId) {
    
    // Generate correlation ID for tracking
    String correlationId = UUID.randomUUID().toString();
    
    for (Long seatId : seatIds) {
        
        // STEP 6A: Check if seat exists and is available
        Optional<SeatBooking> existing = seatBookingRepository
            .findByShowIdAndSeatIdWithLock(showId, seatId);
        
        if (existing.isPresent() && existing.get().getStatus() != AVAILABLE) {
            // Seat already locked/booked by someone else
            return SeatLockResponse.failure("Seat already taken");
        }
        
        // STEP 6B: Create or update seat booking record
        SeatBooking seatBooking = SeatBooking.builder()
            .showId(showId)
            .seatId(seatId)
            .userId(userId)
            .status(SeatStatus.LOCKED)
            .lockExpiry(LocalDateTime.now().plusMinutes(10)) // 10 min lock
            .correlationId(correlationId)
            .build();
        
        // STEP 6C: Save to database (PostgreSQL)
        seatBookingRepository.save(seatBooking);
        // SQL: INSERT INTO seat_bookings (show_id, seat_id, user_id, status, lock_expiry, ...)
        //      VALUES (1, 64, 'akoshti2', 'LOCKED', '2026-02-06 14:35:00', ...)
        
        // STEP 6D: Publish to Kafka (Event Sourcing)
        publishSeatEvent(showId, seatId, userId, "SEAT_LOCKED", correlationId);
        
        // STEP 6E: Publish to Redis (Real-time Updates)
        publishToRedis(showId, seatId, userId, "LOCKED");
    }
    
    // Transaction commits here - all seats locked atomically
    return SeatLockResponse.success(lockExpiry, correlationId, 600);
}
```

**Database State After Step 6:**
```sql
-- PostgreSQL seat_bookings table
+----+----------+---------+-----------+--------+---------------------+
| id | show_id  | seat_id | user_id   | status | lock_expiry         |
+----+----------+---------+-----------+--------+---------------------+
| 1  | 1        | 64      | akoshti2  | LOCKED | 2026-02-06 14:35:00 |
| 2  | 1        | 65      | akoshti2  | LOCKED | 2026-02-06 14:35:00 |
| 3  | 1        | 66      | akoshti2  | LOCKED | 2026-02-06 14:35:00 |
+----+----------+---------+-----------+--------+---------------------+
```

---

### 📨 PHASE 5: Kafka Event Publishing (Audit Trail)

**Step 7: Publish Event to Kafka**
```
Location: SeatLockingService.java (inside lockSeats method)
Action: Publish seat event to Kafka topic
```

```java
private void publishSeatEvent(Long showId, Long seatId, String userId, 
                              String eventType, String correlationId) {
    
    // Create event object
    SeatEvent event = SeatEvent.builder()
        .eventType(eventType)           // "SEAT_LOCKED"
        .showId(showId)                 // 1
        .seatId(seatId)                 // 64
        .userId(userId)                 // "akoshti2"
        .timestamp(LocalDateTime.now()) // "2026-02-06T14:25:13"
        .correlationId(correlationId)   // "64cc684c-c40a-4150-bb64-1dfcdc89cdfe"
        .build();
    
    // Send to Kafka topic "seat-events"
    kafkaTemplate.send("seat-events", event);
    
    log.info("Published SEAT_LOCKED event to Kafka: showId={}, seatId={}, userId={}", 
             showId, seatId, userId);
}
```

**Kafka Message:**
```json
Topic: seat-events
Partition: 0
Offset: 1234
Key: "show-1-seat-64"
Value: {
  "eventType": "SEAT_LOCKED",
  "showId": 1,
  "seatId": 64,
  "userId": "akoshti2",
  "timestamp": "2026-02-06T14:25:13.942",
  "correlationId": "64cc684c-c40a-4150-bb64-1dfcdc89cdfe"
}
```

**Why Kafka?**
- ✅ **Audit Trail** - Permanent record of all seat operations
- ✅ **Event Sourcing** - Can replay events to rebuild state
- ✅ **Decoupling** - Other services can consume events independently
- ✅ **Analytics** - Can analyze booking patterns later
- ✅ **Compliance** - Required for financial audits

---

### 🔴 PHASE 6: Redis Pub/Sub (Real-time Messaging)

**Step 8: Publish to Redis Channel**
```
Location: RedisPubSubService.java
Method: publishSeatUpdate()
```

```java
public void publishSeatUpdate(Long showId, SeatDto seatDto) {
    
    // Create message
    SeatUpdateMessage message = SeatUpdateMessage.builder()
        .showId(showId)                    // 1
        .seatId(seatDto.getSeatId())       // 64
        .status(seatDto.getStatus())       // "LOCKED"
        .userId(seatDto.getLockedByUser()) // "akoshti2"
        .lockExpiry(seatDto.getLockExpiry()) // "2026-02-06T14:35:00"
        .timestamp(System.currentTimeMillis()) // 1738838713942
        .build();
    
    // Publish to Redis channel "seat-updates:1"
    String channel = "seat-updates:" + showId;
    redisTemplate.convertAndSend(channel, message);
    
    log.debug("Published seat update to Redis: show={}, seat={}, status={}", 
              showId, seatDto.getSeatId(), seatDto.getStatus());
}
```

**Redis Pub/Sub:**
```
Channel: seat-updates:1
Message: {
  "showId": 1,
  "seatId": 64,
  "status": "LOCKED",
  "userId": "akoshti2",
  "lockExpiry": "2026-02-06T14:35:00",
  "timestamp": 1738838713942
}
```

**Why Redis?**
- ✅ **Speed** - In-memory, < 1ms latency
- ✅ **Pub/Sub** - Broadcast to all subscribers instantly
- ✅ **Ephemeral** - No need to persist (Kafka already has it)
- ✅ **Real-time** - Perfect for live updates

---

### 🌐 PHASE 7: WebSocket Broadcasting

**Step 9: WebSocket Handler Receives Redis Message**
```
Location: SeatUpdateWebSocketHandler.java
Method: onMessage() (Redis MessageListener)
```

```java
@Override
public void onMessage(Message message, byte[] pattern) {
    
    // Extract showId from channel name "seat-updates:1"
    String channel = new String(message.getChannel());
    Long showId = Long.parseLong(channel.split(":")[1]); // 1
    
    // Parse message body
    String messageBody = new String(message.getBody());
    // messageBody = {"showId":1,"seatId":64,"status":"LOCKED",...}
    
    // Get all WebSocket sessions subscribed to this show
    Set<WebSocketSession> sessions = showSubscriptions.get(showId);
    
    if (sessions != null && !sessions.isEmpty()) {
        
        // Create WebSocket message
        TextMessage wsMessage = new TextMessage(
            String.format("{\"type\":\"seatUpdate\",\"data\":%s}", messageBody)
        );
        
        // Broadcast to all connected clients
        int sentCount = 0;
        for (WebSocketSession session : sessions) {
            if (session.isOpen()) {
                session.sendMessage(wsMessage);
                sentCount++;
            }
        }
        
        log.debug("Broadcasted seat update for show {} to {} clients", 
                  showId, sentCount);
    }
}
```

**WebSocket Message Sent to Browsers:**
```json
{
  "type": "seatUpdate",
  "data": {
    "showId": 1,
    "seatId": 64,
    "status": "LOCKED",
    "userId": "akoshti2",
    "lockExpiry": "2026-02-06T14:35:00",
    "timestamp": 1738838713942
  }
}
```

---

### 💻 PHASE 8: Frontend Receives Updates

**Step 10: Browser B Receives WebSocket Message**
```
Location: seat-selection.component.ts (Browser B)
Method: handleWebSocketMessage()
```

```typescript
handleWebSocketMessage(message: SeatUpdateMessage): void {
  if (message.type === 'seatUpdate' && message.data) {
    const update = message.data;
    
    // Find the seat in local array
    const seat = this.seats.find(s => s.seatId === update.seatId);
    
    if (seat) {
      // Update seat status in UI
      seat.status = update.status;        // "LOCKED"
      seat.lockedByUser = update.userId;  // "akoshti2"
      seat.lockExpiry = update.lockExpiry;
      
      console.log(`🔄 Seat ${update.seatId} updated to ${update.status} in real-time`);
      
      // Angular change detection automatically updates the UI
      // Seat turns orange (locked) on screen
    }
  }
}
```

**Browser B UI Updates:**
```
Before: Seat 64 is gray (available)
After:  Seat 64 is orange (locked)
Time:   < 100ms after User A clicked "Proceed to Payment"
```

---

### 📊 PHASE 9: Kafka Consumer Processing (Background)

**Step 11: Event Consumer Processes Kafka Event**
```
Location: EventConsumerService.java
Method: handleSeatEvent()
```

```java
@KafkaListener(topics = "seat-events", groupId = "booking-service")
public void handleSeatEvent(SeatEvent event) {
    
    log.info("Processing seat event: type={}, showId={}, seatId={}, userId={}", 
             event.getEventType(), event.getShowId(), 
             event.getSeatId(), event.getUserId());
    
    switch (event.getEventType()) {
        case "SEAT_LOCKED":
            // Log for audit trail
            // Could trigger analytics
            // Could send notification
            // Could update cache
            log.debug("Seat locked: showId={}, seatId={}", 
                     event.getShowId(), event.getSeatId());
            break;
            
        case "SEAT_UNLOCKED":
            // Handle unlock event
            break;
            
        case "SEAT_BOOKED":
            // Handle booking confirmation
            // Send confirmation email
            notificationService.sendBookingConfirmation(event);
            break;
    }
}
```

**Why Separate Consumer?**
- ✅ **Decoupling** - Doesn't slow down the main flow
- ✅ **Reliability** - Can retry if processing fails
- ✅ **Scalability** - Can add more consumers
- ✅ **Flexibility** - Easy to add new event handlers

---

## Complete Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────┐
│                         USER A (Browser)                        │
│  Clicks "Proceed to Payment" on Seat Selection Page            │
└────────────────────────────┬────────────────────────────────────┘
                             │
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                    FRONTEND (Angular)                           │
│  1. Navigate to /payment                                        │
│  2. POST /api/seats/lock {showId: 1, seatIds: [64,65,66]}     │
└────────────────────────────┬────────────────────────────────────┘
                             │ HTTP Request
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                  BACKEND (Spring Boot)                          │
│                                                                 │
│  ┌──────────────────────────────────────────────────────────┐  │
│  │ 3. SeatController.lockSeats()                            │  │
│  │    ↓                                                     │  │
│  │ 4. SeatLockingService.lockSeats()                       │  │
│  └──────────────────────────────────────────────────────────┘  │
│                             │                                   │
│              ┌──────────────┼──────────────┐                   │
│              ▼              ▼              ▼                    │
│    ┌─────────────┐  ┌─────────────┐  ┌─────────────┐         │
│    │ PostgreSQL  │  │   Kafka     │  │   Redis     │         │
│    │             │  │             │  │             │         │
│    │ 5. INSERT   │  │ 6. Publish  │  │ 7. Publish  │         │
│    │ seat_       │  │ to          │  │ to          │         │
│    │ bookings    │  │ seat-events │  │ seat-       │         │
│    │             │  │ topic       │  │ updates:1   │         │
│    │ status=     │  │             │  │ channel     │         │
│    │ LOCKED      │  │ Event:      │  │             │         │
│    │             │  │ SEAT_LOCKED │  │ Message:    │         │
│    │ lock_expiry │  │             │  │ {seatId:64, │         │
│    │ = now+10min │  │             │  │  status:    │         │
│    │             │  │             │  │  LOCKED}    │         │
│    └─────────────┘  └──────┬──────┘  └──────┬──────┘         │
│                            │                 │                 │
└────────────────────────────┼─────────────────┼─────────────────┘
                             │                 │
                             ▼                 ▼
              ┌──────────────────┐  ┌──────────────────┐
              │ EventConsumer    │  │ WebSocketHandler │
              │ Service          │  │                  │
              │                  │  │ 8. onMessage()   │
              │ 9. Process event │  │    Receives from │
              │    for audit     │  │    Redis         │
              │    & analytics   │  │                  │
              └──────────────────┘  └────────┬─────────┘
                                              │
                                              ▼
                                   ┌──────────────────────┐
                                   │ Broadcast to all     │
                                   │ WebSocket clients    │
                                   │ subscribed to show 1 │
                                   └──────────┬───────────┘
                                              │
                        ┌─────────────────────┼─────────────────────┐
                        ▼                     ▼                     ▼
              ┌─────────────────┐   ┌─────────────────┐   ┌─────────────────┐
              │ USER B Browser  │   │ USER C Browser  │   │ USER D Browser  │
              │                 │   │                 │   │                 │
              │ 10. Receives    │   │ 10. Receives    │   │ 10. Receives    │
              │     WebSocket   │   │     WebSocket   │   │     WebSocket   │
              │     message     │   │     message     │   │     message     │
              │                 │   │                 │   │                 │
              │ 11. Updates UI  │   │ 11. Updates UI  │   │ 11. Updates UI  │
              │     Seat 64     │   │     Seat 64     │   │     Seat 64     │
              │     turns       │   │     turns       │   │     turns       │
              │     ORANGE      │   │     ORANGE      │   │     ORANGE      │
              │     (locked)    │   │     (locked)    │   │     (locked)    │
              └─────────────────┘   └─────────────────┘   └─────────────────┘
```

---

## Timeline (Latency Breakdown)

```
T+0ms    : User A clicks "Proceed to Payment"
T+10ms   : Frontend navigates to /payment page
T+20ms   : Payment component calls lockSeats()
T+30ms   : HTTP request sent to backend
T+40ms   : Backend receives request, validates JWT
T+50ms   : SeatLockingService starts transaction
T+60ms   : PostgreSQL INSERT (seat_bookings table)
T+70ms   : Kafka publish (seat-events topic)
T+75ms   : Redis publish (seat-updates:1 channel)
T+80ms   : Transaction commits
T+85ms   : HTTP response sent to User A
T+90ms   : User A sees payment page with timer

T+76ms   : Redis broadcasts to WebSocket handler
T+77ms   : WebSocket handler receives message
T+78ms   : WebSocket broadcasts to all clients
T+79ms   : User B's browser receives WebSocket message
T+80ms   : User B's UI updates (seat turns orange)

T+100ms  : Kafka consumer processes event (background)

Total latency for User B: ~80ms (real-time!)
```

---

## Why This Architecture?

### PostgreSQL (Database)
- **Purpose**: Persistent storage, source of truth
- **Why**: ACID transactions, data integrity, queries
- **When**: Every seat lock/unlock/booking

### Kafka (Event Streaming)
- **Purpose**: Event sourcing, audit trail
- **Why**: Permanent record, replay capability, analytics
- **When**: Every significant business event

### Redis (Pub/Sub)
- **Purpose**: Real-time messaging
- **Why**: Fast (< 1ms), ephemeral, broadcast
- **When**: Real-time UI updates

### WebSocket (Live Connection)
- **Purpose**: Push updates to browsers
- **Why**: Bidirectional, low latency, efficient
- **When**: User is viewing seat selection page

---

## Key Takeaways

1. **PostgreSQL** = Persistent truth (what seats are locked)
2. **Kafka** = Event history (audit trail of all operations)
3. **Redis** = Real-time messaging (broadcast to WebSocket)
4. **WebSocket** = Live updates (push to browsers)

All 4 work together to provide:
- ✅ **Data Integrity** (PostgreSQL transactions)
- ✅ **Audit Trail** (Kafka events)
- ✅ **Real-time Updates** (Redis + WebSocket)
- ✅ **Scalability** (Decoupled architecture)
- ✅ **Reliability** (Each component has a specific role)

This is exactly how **BookMyShow** and other large-scale booking systems work! 🎉
