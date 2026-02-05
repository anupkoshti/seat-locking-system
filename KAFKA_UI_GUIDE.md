# Kafka UI - Visual Event Monitoring

## Access Kafka UI

Open your browser and go to:
**http://localhost:8090**

---

## What You'll See

### Topics
The system has 3 main topics:
1. **seat-events** - Seat locking/unlocking events
2. **booking-events** - Booking creation/confirmation events
3. **notification-events** - Notification events

---

## How to View Seat Lock Events

### Step 1: Open Kafka UI
Go to http://localhost:8090

### Step 2: Navigate to Topics
- Click on "Topics" in the left sidebar
- You'll see a list of all topics

### Step 3: Select "seat-events"
- Click on the "seat-events" topic
- Click on the "Messages" tab

### Step 4: View Messages
- Click "Consume" button
- Select "Newest" or "Oldest" to start consuming
- You'll see all seat events in real-time

---

## Testing the Flow

### Test Scenario:
1. **Open Kafka UI** in one browser tab: http://localhost:8090
2. **Navigate to seat-events topic** → Messages tab → Click "Consume"
3. **Open your app** in another tab: http://localhost:4200
4. **Login and select seats**
5. **Proceed to payment**
6. **Watch Kafka UI** - You'll see a new message appear!

### Expected Event Structure:

```json
{
  "eventType": "SEAT_LOCKED",
  "showId": 1,
  "seatId": 64,
  "userId": "akoshti2",
  "timestamp": "2026-02-06T02:25:13.942",
  "correlationId": "64cc684c-c40a-4150-bb64-1dfcdc89cdfe"
}
```

---

## Event Types You'll See

### Seat Events (seat-events topic):
- **SEAT_LOCKED** - When user proceeds to payment
- **SEAT_UNLOCKED** - When lock expires or payment is cancelled
- **SEAT_BOOKED** - When payment is completed

### Booking Events (booking-events topic):
- **BOOKING_CREATED** - When booking is initiated
- **BOOKING_CONFIRMED** - When payment succeeds
- **BOOKING_CANCELLED** - When booking is cancelled

### Notification Events (notification-events topic):
- **BOOKING_CONFIRMATION** - Confirmation email/notification
- **PAYMENT_SUCCESS** - Payment success notification
- **SEAT_LOCK_EXPIRY** - Lock expiry warning

---

## Kafka UI Features

### 1. Live Tail
- Real-time message streaming
- See events as they happen
- Auto-scroll to latest messages

### 2. Message Details
- Click on any message to see full JSON
- View headers, key, value
- See timestamp and partition info

### 3. Search & Filter
- Search by key or value
- Filter by timestamp
- Filter by partition

### 4. Topic Statistics
- Message count
- Partition count
- Consumer groups
- Replication factor

---

## Architecture Flow

```
User locks seat
       ↓
SeatLockingService.lockSeats()
       ↓
Save to Database
       ↓
Publish to Kafka: "seat-events"
       ↓
EventConsumerService receives
       ↓
Process event (logging, analytics, etc.)
       ↓
Publish to Redis: "seat-updates:1"
       ↓
WebSocket broadcasts to all clients
```

---

## Useful Kafka UI Pages

### Topics Page
- **URL**: http://localhost:8090/ui/clusters/booking-cluster/topics
- **Shows**: All topics, message count, partitions

### Consumers Page
- **URL**: http://localhost:8090/ui/clusters/booking-cluster/consumers
- **Shows**: Active consumer groups, lag, offset

### Brokers Page
- **URL**: http://localhost:8090/ui/clusters/booking-cluster/brokers
- **Shows**: Broker health, disk usage, throughput

---

## Troubleshooting

### Kafka UI not loading?
```bash
# Check if container is running
docker ps | grep kafka-ui

# Check logs
docker logs booking-kafka-ui

# Restart if needed
docker-compose restart kafka-ui
```

### No messages appearing?
1. Make sure you clicked "Consume" button
2. Select "Newest" to see new messages
3. Try locking a seat to generate an event
4. Check backend logs to ensure events are being published

### Connection error?
```bash
# Check Kafka is running
docker ps | grep kafka

# Restart Kafka
docker-compose restart kafka zookeeper
```

---

## Quick Test

1. Open Kafka UI: http://localhost:8090
2. Go to Topics → seat-events → Messages
3. Click "Consume" → Select "Newest"
4. In another tab, lock a seat (proceed to payment)
5. Watch the message appear in Kafka UI! 🎉

---

## Event Flow Example

### When you lock a seat:

**1. Backend publishes to Kafka:**
```
Topic: seat-events
Key: show-1-seat-64
Value: {
  "eventType": "SEAT_LOCKED",
  "showId": 1,
  "seatId": 64,
  "userId": "akoshti2",
  "timestamp": "2026-02-06T02:25:13.942",
  "correlationId": "64cc684c-c40a-4150-bb64-1dfcdc89cdfe"
}
```

**2. You see it in Kafka UI:**
- Message appears in real-time
- Shows full JSON payload
- Displays timestamp and partition

**3. Consumer processes it:**
- EventConsumerService receives the event
- Logs it for audit trail
- Can trigger additional actions

---

## Benefits of Kafka

✅ **Event Sourcing** - Complete audit trail of all seat operations  
✅ **Decoupling** - Services communicate via events  
✅ **Scalability** - Can handle millions of events  
✅ **Reliability** - Messages are persisted and replayed  
✅ **Real-time** - Events processed as they happen  
✅ **Analytics** - Can analyze booking patterns  

---

## Summary

Kafka UI is now running at **http://localhost:8090**

You can:
- View all seat lock/unlock events in real-time
- See booking events
- Monitor notification events
- Debug event flow
- Analyze system behavior

Try it now! Lock a seat and watch the event appear in Kafka UI! 🚀
