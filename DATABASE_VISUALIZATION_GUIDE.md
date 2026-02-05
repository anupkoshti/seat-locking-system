# PostgreSQL Database Visualization Guide

## 🎯 Quick Access

**pgAdmin Web UI**: http://localhost:5050

**Credentials:**
- Email: `admin@booking.com`
- Password: `admin`

---

## Option 1: pgAdmin (Web-based GUI) - RECOMMENDED! 🌟

### Step 1: Open pgAdmin
Go to: **http://localhost:5050**

### Step 2: Login
- Email: `admin@booking.com`
- Password: `admin`

### Step 3: Add Server Connection

1. **Right-click on "Servers"** in left sidebar
2. **Click "Register" → "Server"**

3. **General Tab:**
   - Name: `Booking System`

4. **Connection Tab:**
   - Host: `postgres` (or `localhost` if not working)
   - Port: `5432`
   - Maintenance database: `booking_system`
   - Username: `booking_user`
   - Password: `booking_pass`
   - Save password: ✅ Check this

5. **Click "Save"**

### Step 4: Browse Your Database

Navigate in left sidebar:
```
Servers
  └─ Booking System
      └─ Databases
          └─ booking_system
              └─ Schemas
                  └─ public
                      └─ Tables
```

### Step 5: View Tables

**Available Tables:**
- `users` - User accounts
- `roles` - User roles (ADMIN, USER)
- `user_roles` - User-role mapping
- `refresh_tokens` - JWT refresh tokens
- `movies` - Movie information
- `theaters` - Theater information
- `shows` - Movie showings
- `seats` - Seat master data
- `seat_bookings` - **Seat locks and bookings** ⭐
- `bookings` - Booking records
- `booking_seats` - Booking-seat mapping

### Step 6: Query Data

**Right-click on any table** → **View/Edit Data** → **All Rows**

Or use the **Query Tool** (Tools → Query Tool):

```sql
-- View all locked seats
SELECT * FROM seat_bookings 
WHERE status = 'LOCKED' 
ORDER BY lock_expiry DESC;

-- View all bookings
SELECT * FROM bookings 
ORDER BY created_at DESC;

-- View users
SELECT id, username, email, created_at FROM users;

-- View movies and shows
SELECT m.title, s.show_time, s.price 
FROM movies m 
JOIN shows s ON m.id = s.movie_id;
```

---

## Option 2: Command Line (psql)

### Quick Access:
```bash
docker exec -it booking-postgres psql -U booking_user -d booking_system
```

### Useful Commands:

```sql
-- List all tables
\dt

-- Describe table structure
\d seat_bookings

-- View locked seats
SELECT * FROM seat_bookings WHERE status = 'LOCKED';

-- View all bookings
SELECT * FROM bookings ORDER BY created_at DESC LIMIT 10;

-- Count seats by status
SELECT status, COUNT(*) 
FROM seat_bookings 
GROUP BY status;

-- View seat locks with user info
SELECT 
    sb.id,
    sb.show_id,
    sb.seat_id,
    sb.status,
    sb.user_id,
    sb.lock_expiry,
    u.username,
    u.email
FROM seat_bookings sb
LEFT JOIN users u ON sb.user_id = u.username
WHERE sb.status = 'LOCKED'
ORDER BY sb.lock_expiry DESC;

-- Exit psql
\q
```

---

## Option 3: DBeaver (Desktop Application)

### Download:
https://dbeaver.io/download/

### Connection Settings:
- Host: `localhost`
- Port: `5432`
- Database: `booking_system`
- Username: `booking_user`
- Password: `booking_pass`

---

## Option 4: VS Code Extension

### Install Extension:
1. Open VS Code
2. Go to Extensions (Cmd+Shift+X)
3. Search for "PostgreSQL" by Chris Kolkman
4. Install it

### Connect:
1. Click PostgreSQL icon in sidebar
2. Add connection:
   - Host: `localhost`
   - Port: `5432`
   - Database: `booking_system`
   - Username: `booking_user`
   - Password: `booking_pass`

---

## Useful Queries for Testing

### 1. View Current Seat Locks
```sql
SELECT 
    sb.id,
    s.show_id,
    s.seat_number,
    s.row_number,
    sb.status,
    sb.user_id,
    sb.lock_expiry,
    CASE 
        WHEN sb.lock_expiry < NOW() THEN 'EXPIRED'
        ELSE 'ACTIVE'
    END as lock_status,
    EXTRACT(EPOCH FROM (sb.lock_expiry - NOW())) as seconds_remaining
FROM seat_bookings sb
JOIN seats s ON sb.seat_id = s.id
WHERE sb.status = 'LOCKED'
ORDER BY sb.lock_expiry DESC;
```

### 2. View Booking History
```sql
SELECT 
    b.id,
    b.user_id,
    u.username,
    b.show_id,
    b.total_amount,
    b.status,
    b.created_at,
    COUNT(bs.seat_id) as num_seats
FROM bookings b
JOIN users u ON b.user_id = u.id
LEFT JOIN booking_seats bs ON b.id = bs.booking_id
GROUP BY b.id, u.username
ORDER BY b.created_at DESC
LIMIT 20;
```

### 3. View Seat Availability by Show
```sql
SELECT 
    s.id as show_id,
    m.title as movie,
    s.show_time,
    COUNT(CASE WHEN sb.status = 'AVAILABLE' THEN 1 END) as available_seats,
    COUNT(CASE WHEN sb.status = 'LOCKED' THEN 1 END) as locked_seats,
    COUNT(CASE WHEN sb.status = 'BOOKED' THEN 1 END) as booked_seats,
    COUNT(*) as total_seats
FROM shows s
JOIN movies m ON s.movie_id = m.id
JOIN seat_bookings sb ON sb.show_id = s.id
GROUP BY s.id, m.title, s.show_time
ORDER BY s.show_time;
```

### 4. View User Activity
```sql
SELECT 
    u.username,
    u.email,
    COUNT(DISTINCT b.id) as total_bookings,
    SUM(b.total_amount) as total_spent,
    MAX(b.created_at) as last_booking
FROM users u
LEFT JOIN bookings b ON u.id = b.user_id
GROUP BY u.id, u.username, u.email
ORDER BY total_bookings DESC;
```

### 5. View Expired Locks (Should be cleaned up)
```sql
SELECT 
    sb.id,
    sb.show_id,
    sb.seat_id,
    sb.user_id,
    sb.lock_expiry,
    NOW() - sb.lock_expiry as expired_duration
FROM seat_bookings sb
WHERE sb.status = 'LOCKED' 
  AND sb.lock_expiry < NOW()
ORDER BY sb.lock_expiry DESC;
```

---

## Real-Time Monitoring

### Watch Seat Locks in Real-Time

**Terminal 1 - Watch Database:**
```bash
# Run this in terminal
watch -n 1 'docker exec -it booking-postgres psql -U booking_user -d booking_system -c "SELECT id, show_id, seat_id, status, user_id, lock_expiry FROM seat_bookings WHERE status = '\''LOCKED'\'' ORDER BY lock_expiry DESC LIMIT 10;"'
```

**Terminal 2 - Your Application:**
```bash
# Lock seats and watch them appear in Terminal 1
```

---

## Database Schema Visualization

### View Table Relationships in pgAdmin:

1. **Right-click on "booking_system" database**
2. **Select "ERD For Database"**
3. **See visual diagram of all tables and relationships**

### Key Relationships:

```
users
  ├─→ bookings (user_id)
  ├─→ seat_bookings (user_id)
  └─→ refresh_tokens (user_id)

movies
  └─→ shows (movie_id)

shows
  └─→ seat_bookings (show_id)

theaters
  ├─→ shows (theater_id)
  └─→ seats (theater_id)

seats
  └─→ seat_bookings (seat_id)

bookings
  └─→ booking_seats (booking_id)
```

---

## Testing Workflow

### 1. Open pgAdmin
http://localhost:5050

### 2. Open Query Tool
Tools → Query Tool

### 3. Run Initial Query
```sql
SELECT * FROM seat_bookings WHERE status = 'LOCKED';
```

### 4. Lock a Seat in Your App
- Open browser: http://localhost:4200
- Login
- Select movie → show → seats
- Click "Proceed to Payment"

### 5. Refresh Query in pgAdmin
Press F5 or click Execute button

### 6. See the Lock!
```sql
-- You should see new row with:
status = 'LOCKED'
user_id = 'your-username'
lock_expiry = NOW() + 10 minutes
```

---

## Troubleshooting

### Can't connect to pgAdmin?

**Check if container is running:**
```bash
docker ps | grep pgadmin
```

**Check logs:**
```bash
docker logs booking-pgadmin
```

**Restart pgAdmin:**
```bash
docker-compose restart pgadmin
```

### Can't connect to PostgreSQL from pgAdmin?

**Try these hosts in order:**
1. `postgres` (container name)
2. `localhost`
3. `host.docker.internal` (Mac/Windows)
4. `172.17.0.1` (Linux)

### Connection refused?

**Check PostgreSQL is running:**
```bash
docker ps | grep postgres
```

**Test connection from command line:**
```bash
docker exec -it booking-postgres psql -U booking_user -d booking_system -c "SELECT 1;"
```

---

## Quick Reference

### Connection Details:
```
Host: postgres (or localhost)
Port: 5432
Database: booking_system
Username: booking_user
Password: booking_pass
```

### pgAdmin Access:
```
URL: http://localhost:5050
Email: admin@booking.com
Password: admin
```

### Important Tables:
- `seat_bookings` - Seat locks and bookings ⭐
- `bookings` - Booking records
- `users` - User accounts
- `shows` - Movie showings
- `movies` - Movie information

---

## Summary

**Best Option**: pgAdmin at http://localhost:5050

**Quick CLI**: 
```bash
docker exec -it booking-postgres psql -U booking_user -d booking_system
```

**Watch Real-Time**:
```bash
watch -n 1 'docker exec booking-postgres psql -U booking_user -d booking_system -c "SELECT * FROM seat_bookings WHERE status = '\''LOCKED'\'';"'
```

Now you can visually see:
- ✅ Seat locks in real-time
- ✅ Booking history
- ✅ User activity
- ✅ Database schema
- ✅ Table relationships

Happy exploring! 🚀
