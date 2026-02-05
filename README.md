# Real-Time Seat Booking System (BookMyShow Clone)

**Tagline**: Built a distributed real-time seat booking platform handling concurrent reservations using Kafka-driven workflows, seat locking, and transactional consistency.

## Architecture Overview

```
Frontend (React)
    ↓
Booking API (Spring Boot)
    ↓
PostgreSQL (seat locking)
    ↓
Kafka (events)
    ↓
Payment / Notification services
```

## Key Features

- **Concurrent Seat Locking**: Handles race conditions when multiple users select the same seat
- **Distributed Transactions**: Ensures data consistency across services
- **Event-Driven Architecture**: Uses Kafka for async workflows
- **Real-time Updates**: WebSocket integration for live seat status
- **Payment Simulation**: Complete booking flow with timeout handling

## Services

1. **Show Service** - Movies, theaters, seat layouts
2. **Booking Service** - Core seat locking and reservation logic
3. **Payment Service** - Payment processing simulation
4. **Notification Service** - Booking confirmations

## Tech Stack

**Backend:**
- Spring Boot
- PostgreSQL
- Apache Kafka
- Redis (optional)
- Docker

**Frontend:**
- React
- WebSocket
- Material-UI

## Getting Started

### Quick Start
```bash
# Make startup script executable and run
chmod +x start.sh
./start.sh
```

### Manual Setup
```bash
# 1. Start infrastructure services
docker-compose up -d

# 2. Wait for services to be ready (30 seconds)
sleep 30

# 3. Build and run Spring Boot application
./mvnw clean spring-boot:run
```

### Application URLs
- **API Base**: http://localhost:8080/api
- **WebSocket**: ws://localhost:8080/ws
- **Health Check**: http://localhost:8080/actuator/health

## 🔥 Testing the Seat Locking Mechanism

### 1. Get Available Shows
```bash
curl http://localhost:8080/api/shows
```

### 2. View Seat Map
```bash
curl http://localhost:8080/api/seats/1
```

### 3. Lock a Seat (THE CRITICAL ENDPOINT)
```bash
curl -X POST http://localhost:8080/api/seats/lock \
  -H 'Content-Type: application/json' \
  -d '{"showId":1,"seatId":1,"userId":"user123"}'
```

### 4. Try to Lock Same Seat (Should Fail)
```bash
curl -X POST http://localhost:8080/api/seats/lock \
  -H 'Content-Type: application/json' \
  -d '{"showId":1,"seatId":1,"userId":"user456"}'
```

### 5. Create Booking
```bash
curl -X POST http://localhost:8080/api/bookings \
  -H 'Content-Type: application/json' \
  -d '{
    "showId":1,
    "seatIds":[1],
    "userId":"user123",
    "userEmail":"user@example.com",
    "userName":"John Doe"
  }'
```

### 6. Process Payment
```bash
curl -X POST http://localhost:8080/api/payments/process \
  -H 'Content-Type: application/json' \
  -d '{
    "paymentId":"PAY123456789",
    "amount":250.00,
    "userId":"user123",
    "paymentMethod":"CARD"
  }'
```

## 🎯 Interview Demo Script

**"What happens when 100 users click the same seat?"**

1. **Show the seat locking endpoint**
2. **Explain pessimistic locking**: `SELECT FOR UPDATE`
3. **Demonstrate race condition prevention**
4. **Show automatic cleanup** of expired locks
5. **Explain event-driven architecture** with Kafka

## 📊 Database Queries to Show Locking

```sql
-- View seat booking status
SELECT sb.id, s.row_number, s.seat_number, sb.status, sb.user_id, sb.lock_expiry
FROM seat_bookings sb
JOIN seats s ON sb.seat_id = s.id
WHERE sb.show_id = 1
ORDER BY s.row_number, s.seat_number;

-- See active locks
SELECT * FROM seat_bookings 
WHERE status = 'LOCKED' AND lock_expiry > NOW();

-- Check lock expiry cleanup
SELECT COUNT(*) as expired_locks 
FROM seat_bookings 
WHERE status = 'LOCKED' AND lock_expiry < NOW();
```