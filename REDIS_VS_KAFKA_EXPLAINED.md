# Redis vs Kafka: What's the Difference?

## TL;DR

In our system:
- **Redis** = Pub/Sub for **real-time messaging** (ephemeral, fast, < 1ms)
- **Kafka** = Event streaming for **audit trail** (persistent, durable, replay)

We're using Redis as **Pub/Sub**, NOT as a cache!

---

## What is Redis in Our System?

### Redis Pub/Sub (What We're Using)

**Purpose**: Real-time message broadcasting  
**Use Case**: Notify all WebSocket connections about seat updates  
**Persistence**: NO - Messages are ephemeral (fire and forget)  
**Speed**: < 1ms latency  

```java
// Publishing to Redis
redisTemplate.convertAndSend("seat-updates:1", message);

// Subscribing to Redis
redisMessageListenerContainer.addMessageListener(
    this,
    new PatternTopic("seat-updates:*")
);
```

**How it works:**
```
Publisher → Redis Channel → All Subscribers (instantly)
```

**Characteristics:**
- ✅ **Instant delivery** - Subscribers receive messages immediately
- ✅ **Broadcast** - All subscribers get the same message
- ❌ **No persistence** - If no one is listening, message is lost
- ❌ **No replay** - Can't read old messages
- ❌ **No ordering guarantee** - Messages may arrive out of order

---

## Redis Pub/Sub vs Redis Cache

### Redis as Cache (NOT what we're using)

```java
// Cache example (NOT in our system)
redisTemplate.opsForValue().set("seat:64", seatData, 10, TimeUnit.MINUTES);
String cachedSeat = redisTemplate.opsForValue().get("seat:64");
```

**Purpose**: Store frequently accessed data in memory  
**Use Case**: Cache database queries, session data, etc.  
**Persistence**: YES - Data stays until expired or evicted  

### Redis as Pub/Sub (What we're using)

```java
// Pub/Sub example (OUR system)
redisTemplate.convertAndSend("seat-updates:1", message);
```

**Purpose**: Broadcast messages to multiple subscribers  
**Use Case**: Real-time notifications, live updates  
**Persistence**: NO - Messages are ephemeral  

---

## Kafka vs Redis: The Key Differences

### Comparison Table

| Feature | Kafka | Redis Pub/Sub |
|---------|-------|---------------|
| **Purpose** | Event streaming & storage | Real-time messaging |
| **Persistence** | ✅ YES - Stores events on disk | ❌ NO - Ephemeral |
| **Durability** | ✅ YES - Survives restarts | ❌ NO - Lost on restart |
| **Replay** | ✅ YES - Can replay old events | ❌ NO - Fire and forget |
| **Ordering** | ✅ YES - Guaranteed per partition | ❌ NO - No guarantee |
| **Latency** | ~10-50ms | < 1ms |
| **Throughput** | Millions/sec | Millions/sec |
| **Storage** | Disk (TB scale) | Memory (GB scale) |
| **Use Case** | Audit trail, event sourcing | Real-time notifications |
| **Consumer Groups** | ✅ YES - Load balancing | ❌ NO - All get same message |
| **Offset Management** | ✅ YES - Track position | ❌ NO - No concept of offset |
| **Retention** | Days/weeks/forever | None (instant delivery) |

---

## Why Use Both Kafka AND Redis?

### They Serve Different Purposes!

```
┌─────────────────────────────────────────────────────────────┐
│                    Seat Lock Event                          │
└────────────────────┬────────────────────────────────────────┘
                     │
        ┌────────────┴────────────┐
        ▼                         ▼
┌───────────────┐         ┌───────────────┐
│    Kafka      │         │  Redis Pub/Sub│
│               │         │               │
│ Purpose:      │         │ Purpose:      │
│ Audit Trail   │         │ Real-time     │
│ Event Sourcing│         │ Notifications │
│               │         │               │
│ Persistent:   │         │ Ephemeral:    │
│ ✅ YES        │         │ ❌ NO         │
│               │         │               │
│ Replay:       │         │ Instant:      │
│ ✅ YES        │         │ ✅ YES        │
│               │         │               │
│ Latency:      │         │ Latency:      │
│ ~10-50ms      │         │ < 1ms         │
└───────┬───────┘         └───────┬───────┘
        │                         │
        ▼                         ▼
┌───────────────┐         ┌───────────────┐
│ EventConsumer │         │ WebSocket     │
│ Service       │         │ Handler       │
│               │         │               │
│ - Audit logs  │         │ - Broadcast   │
│ - Analytics   │         │   to browsers │
│ - Compliance  │         │ - < 100ms     │
│ - Retry logic │         │   delivery    │
└───────────────┘         └───────────────┘
```

---

## Our System's Architecture

### When a Seat is Locked:

```java
@Transactional
public SeatLockResponse lockSeats(Long showId, List<Long> seatIds, String userId) {
    
    // 1. Save to PostgreSQL (source of truth)
    seatBookingRepository.save(seatBooking);
    
    // 2. Publish to Kafka (audit trail)
    kafkaTemplate.send("seat-events", seatEvent);
    
    // 3. Publish to Redis (real-time updates)
    redisTemplate.convertAndSend("seat-updates:" + showId, message);
    
    return response;
}
```

### Why Publish to Both?

**Kafka (Event Streaming):**
```java
// Kafka stores the event permanently
kafkaTemplate.send("seat-events", SeatEvent.builder()
    .eventType("SEAT_LOCKED")
    .showId(1)
    .seatId(64)
    .userId("akoshti2")
    .timestamp(LocalDateTime.now())
    .correlationId("abc-123")
    .build()
);
```

**Benefits:**
- ✅ **Audit Trail** - Permanent record for compliance
- ✅ **Event Sourcing** - Can rebuild state from events
- ✅ **Analytics** - Analyze booking patterns later
- ✅ **Debugging** - Trace what happened and when
- ✅ **Replay** - Reprocess events if needed

**Redis (Pub/Sub):**
```java
// Redis broadcasts to all active WebSocket connections
redisTemplate.convertAndSend("seat-updates:1", SeatUpdateMessage.builder()
    .showId(1)
    .seatId(64)
    .status("LOCKED")
    .userId("akoshti2")
    .timestamp(System.currentTimeMillis())
    .build()
);
```

**Benefits:**
- ✅ **Speed** - < 1ms latency
- ✅ **Real-time** - Instant delivery to all subscribers
- ✅ **Lightweight** - No persistence overhead
- ✅ **Simple** - Fire and forget

---

## Detailed Flow Comparison

### Kafka Flow (Audit Trail)

```
1. Seat locked
   ↓
2. Publish to Kafka topic "seat-events"
   ↓
3. Kafka stores event on disk (persistent)
   ↓
4. EventConsumerService reads from Kafka
   ↓
5. Process event:
   - Log for audit
   - Update analytics
   - Trigger notifications
   - Store in data warehouse
   ↓
6. Event stays in Kafka (can replay anytime)
```

**Kafka Message:**
```json
{
  "topic": "seat-events",
  "partition": 0,
  "offset": 12345,
  "timestamp": 1738838713942,
  "key": "show-1-seat-64",
  "value": {
    "eventType": "SEAT_LOCKED",
    "showId": 1,
    "seatId": 64,
    "userId": "akoshti2",
    "timestamp": "2026-02-06T14:25:13.942",
    "correlationId": "64cc684c-c40a-4150-bb64-1dfcdc89cdfe"
  }
}
```

**Stored on disk, can be read later:**
```bash
# Read events from Kafka (even old ones)
kafka-console-consumer --topic seat-events --from-beginning

# Events from 1 week ago are still there!
```

---

### Redis Flow (Real-time Updates)

```
1. Seat locked
   ↓
2. Publish to Redis channel "seat-updates:1"
   ↓
3. Redis broadcasts to all subscribers (in-memory)
   ↓
4. WebSocket handler receives message
   ↓
5. Broadcast to all connected browsers
   ↓
6. Message is gone (not stored)
```

**Redis Message:**
```json
{
  "channel": "seat-updates:1",
  "message": {
    "showId": 1,
    "seatId": 64,
    "status": "LOCKED",
    "userId": "akoshti2",
    "lockExpiry": "2026-02-06T14:35:00",
    "timestamp": 1738838713942
  }
}
```

**NOT stored, ephemeral:**
```bash
# If you subscribe to Redis channel now, you won't see old messages
redis-cli
> SUBSCRIBE seat-updates:1
# Only new messages from this point forward
```

---

## Real-World Analogy

### Kafka = Newspaper Archive
- **Permanent record** - All past issues stored
- **Can look back** - Read yesterday's news
- **Organized** - Indexed by date
- **Durable** - Survives power outage
- **Slower** - Need to retrieve from storage

### Redis Pub/Sub = Live TV Broadcast
- **Real-time** - Happening now
- **Can't rewind** - Miss it and it's gone
- **Fast** - Instant delivery
- **Ephemeral** - Not recorded
- **Broadcast** - Everyone watching sees the same thing

---

## Code Examples

### Publishing to Kafka

```java
@Service
public class SeatLockingService {
    
    @Autowired
    private KafkaTemplate<String, SeatEvent> kafkaTemplate;
    
    public void lockSeat(Long showId, Long seatId, String userId) {
        // Create event
        SeatEvent event = SeatEvent.builder()
            .eventType("SEAT_LOCKED")
            .showId(showId)
            .seatId(seatId)
            .userId(userId)
            .timestamp(LocalDateTime.now())
            .build();
        
        // Publish to Kafka (persistent)
        kafkaTemplate.send("seat-events", event);
        
        // Event is now stored in Kafka
        // Can be consumed by multiple services
        // Can be replayed later
    }
}
```

### Consuming from Kafka

```java
@Service
public class EventConsumerService {
    
    @KafkaListener(topics = "seat-events", groupId = "booking-service")
    public void handleSeatEvent(SeatEvent event) {
        // This runs asynchronously
        // Can retry if fails
        // Can process old events
        
        log.info("Processing event: {}", event);
        
        // Audit logging
        auditService.log(event);
        
        // Analytics
        analyticsService.track(event);
        
        // Notifications
        if (event.getEventType().equals("SEAT_BOOKED")) {
            notificationService.sendConfirmation(event);
        }
    }
}
```

---

### Publishing to Redis

```java
@Service
public class RedisPubSubService {
    
    @Autowired
    private RedisTemplate<String, Object> redisTemplate;
    
    public void publishSeatUpdate(Long showId, SeatDto seatDto) {
        // Create message
        SeatUpdateMessage message = SeatUpdateMessage.builder()
            .showId(showId)
            .seatId(seatDto.getSeatId())
            .status(seatDto.getStatus())
            .userId(seatDto.getLockedByUser())
            .timestamp(System.currentTimeMillis())
            .build();
        
        // Publish to Redis (ephemeral)
        String channel = "seat-updates:" + showId;
        redisTemplate.convertAndSend(channel, message);
        
        // Message is broadcast instantly
        // Not stored anywhere
        // If no one is listening, it's lost
    }
}
```

### Subscribing to Redis

```java
@Component
public class SeatUpdateWebSocketHandler implements MessageListener {
    
    @PostConstruct
    public void init() {
        // Subscribe to Redis channels
        redisMessageListenerContainer.addMessageListener(
            this,
            new PatternTopic("seat-updates:*")
        );
    }
    
    @Override
    public void onMessage(Message message, byte[] pattern) {
        // This is called instantly when message is published
        // No delay, no storage, just instant delivery
        
        String channel = new String(message.getChannel());
        String messageBody = new String(message.getBody());
        
        // Broadcast to WebSocket clients
        broadcastToClients(messageBody);
    }
}
```

---

## Performance Comparison

### Kafka Performance

```
Write Latency:  10-50ms (disk write)
Read Latency:   5-20ms (disk read)
Throughput:     Millions of messages/sec
Storage:        Terabytes (disk-based)
Retention:      Days/weeks/forever
Durability:     ✅ Survives crashes
Ordering:       ✅ Guaranteed per partition
Replay:         ✅ Can read old messages
```

### Redis Pub/Sub Performance

```
Write Latency:  < 1ms (in-memory)
Read Latency:   < 1ms (in-memory)
Throughput:     Millions of messages/sec
Storage:        None (ephemeral)
Retention:      None (instant delivery)
Durability:     ❌ Lost on crash
Ordering:       ❌ No guarantee
Replay:         ❌ Can't read old messages
```

---

## When to Use What?

### Use Kafka When:
✅ You need **audit trail** (compliance, legal)  
✅ You need **event sourcing** (rebuild state)  
✅ You need **replay** (reprocess events)  
✅ You need **durability** (survive crashes)  
✅ You need **ordering** (sequence matters)  
✅ You need **analytics** (process historical data)  

**Examples:**
- Financial transactions
- Order history
- User activity logs
- System events
- Compliance records

### Use Redis Pub/Sub When:
✅ You need **real-time** (< 1ms latency)  
✅ You need **broadcast** (all subscribers get message)  
✅ You don't need **persistence** (ephemeral is fine)  
✅ You don't need **replay** (only current state matters)  
✅ You need **speed** (in-memory)  

**Examples:**
- Live notifications
- Real-time dashboards
- Chat messages
- Live sports scores
- Stock price updates
- Seat availability updates (our use case!)

---

## Why Not Just Use Kafka for Everything?

### Problem with Kafka for Real-time Updates:

```
User A locks seat
    ↓
Publish to Kafka (10-50ms)
    ↓
Kafka stores on disk
    ↓
Consumer reads from Kafka (5-20ms)
    ↓
Consumer broadcasts to WebSocket
    ↓
User B sees update

Total: 15-70ms + processing time
```

### Solution with Redis:

```
User A locks seat
    ↓
Publish to Redis (< 1ms)
    ↓
Redis broadcasts instantly
    ↓
WebSocket handler receives (< 1ms)
    ↓
Broadcast to User B
    ↓
User B sees update

Total: < 5ms
```

**Redis is 10-20x faster for real-time updates!**

---

## Summary

### Our System Uses:

**PostgreSQL** (Database)
- Purpose: Persistent storage, source of truth
- What: Seat bookings, user data, movies
- Why: ACID transactions, queries, data integrity

**Kafka** (Event Streaming)
- Purpose: Audit trail, event sourcing
- What: All business events (SEAT_LOCKED, BOOKING_CREATED, etc.)
- Why: Compliance, analytics, replay, debugging

**Redis Pub/Sub** (Real-time Messaging)
- Purpose: Instant notifications
- What: Seat status updates for WebSocket
- Why: Speed (< 1ms), broadcast, real-time

**WebSocket** (Live Connection)
- Purpose: Push updates to browsers
- What: Seat updates to connected users
- Why: Bidirectional, persistent, efficient

### The Perfect Combination:

```
PostgreSQL = What is the current state?
Kafka      = What happened in the past?
Redis      = What just happened right now?
WebSocket  = Tell everyone immediately!
```

All four work together to provide:
- ✅ **Data Integrity** (PostgreSQL)
- ✅ **Audit Trail** (Kafka)
- ✅ **Real-time Updates** (Redis + WebSocket)
- ✅ **Scalability** (All components scale independently)

This is exactly how **BookMyShow**, **Uber**, **Netflix**, and other large-scale systems work! 🚀
