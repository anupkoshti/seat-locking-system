# Seat Locking Implementation - Real-Time Updates

## Overview
Implemented immediate seat locking when users select seats, with a 10-minute lock duration and real-time updates for all users.

## Changes Made

### 1. Backend Configuration (application.yml)
```yaml
booking:
  seat-lock-duration-minutes: 10  # Changed from 2 to 10 minutes
  payment-timeout-minutes: 15     # Changed from 5 to 15 minutes
  cleanup-expired-locks-interval: 30000 # 30 seconds
```

### 2. Frontend - Seat Selection Component

#### Immediate Lock on Selection
- When a user clicks a seat, it immediately calls the lock API
- Seat status changes to `LOCKED` in real-time
- Lock timer starts showing countdown (10 minutes)
- Other users see the seat as locked immediately

#### Auto-Unlock on Deselection
- When a user deselects a seat, it calls the unlock API
- Seat becomes available for other users immediately

#### Real-Time Seat Map Refresh
- Seat map refreshes every 5 seconds automatically
- Users see when other users lock/unlock seats
- Preserves user's own selections during refresh

#### Lock Timer Display
- Shows countdown timer: "Seats locked for: 9:45"
- Visual indicator with pulsing animation
- Alerts user when lock expires
- Auto-reloads seat map on expiry

### 3. User Experience Flow

#### Scenario 1: User Selects Seats
```
1. User clicks seat → API call to lock seat
2. Seat turns purple (selected) immediately
3. Timer starts: "Seats locked for: 10:00"
4. Other users see seat as orange (locked)
5. User can proceed to payment within 10 minutes
```

#### Scenario 2: User Deselects Seat
```
1. User clicks selected seat → API call to unlock
2. Seat turns gray (available) immediately
3. Other users can now select it
```

#### Scenario 3: Lock Expires
```
1. Timer reaches 0:00
2. Alert: "Your seat lock has expired"
3. Selected seats cleared
4. Seat map refreshes
5. User must select seats again
```

#### Scenario 4: Another User Locks Seat
```
1. User A is viewing seat map
2. User B locks a seat
3. Within 5 seconds, User A sees seat turn orange
4. User A cannot select that seat
```

## API Endpoints Used

### Lock Seats
```http
POST /api/seats/lock
Authorization: Bearer <token>
Content-Type: application/json

{
  "showId": 1,
  "seatIds": [12]
}

Response:
{
  "success": true,
  "message": "Seat locked successfully",
  "lockExpiry": "2026-02-06T02:00:00",
  "lockDurationSeconds": 600,
  "correlationId": "MULTI-1738789200001"
}
```

### Unlock Seats
```http
POST /api/seats/unlock
Authorization: Bearer <token>
Content-Type: application/json

{
  "showId": 1,
  "seatIds": [12]
}
```

### Get Seat Map (Auto-refreshes every 5 seconds)
```http
GET /api/seats/{showId}

Response:
[
  {
    "seatId": 12,
    "rowNumber": "F",
    "seatNumber": 12,
    "status": "LOCKED",
    "lockedByUser": "user123"
  }
]
```

## Concurrency Protection

### Database Level
- Pessimistic locking with `SELECT FOR UPDATE`
- Only one transaction can lock a seat at a time
- Other requests block until lock is released

### Application Level
- Lock expiry: 10 minutes
- Scheduled cleanup every 30 seconds
- Kafka events for distributed systems

### Frontend Level
- Optimistic UI updates
- Error handling for race conditions
- Auto-refresh to show current state

## Visual Indicators

### Seat Colors
- **Gray**: Available - can be selected
- **Purple**: Selected by current user
- **Orange**: Locked by another user
- **Red**: Booked - permanently unavailable

### Timer Display
- **Orange badge** with pulsing animation
- **Format**: MM:SS (e.g., "9:45")
- **Icon**: ⏱️ timer emoji
- **Warning**: Turns red when < 1 minute

## Testing the Feature

### Test 1: Single User Flow
1. Login as user1
2. Select a seat → Should lock immediately
3. See timer counting down from 10:00
4. Deselect seat → Should unlock immediately

### Test 2: Concurrent Users
1. Open two browser windows (incognito for second user)
2. Login as user1 in window 1
3. Login as user2 in window 2
4. User1 selects seat F-12
5. User2 should see F-12 turn orange within 5 seconds
6. User2 cannot select F-12
7. User1 deselects F-12
8. User2 should see F-12 turn gray within 5 seconds

### Test 3: Lock Expiry
1. Login and select a seat
2. Wait 10 minutes (or change config to 1 minute for testing)
3. Timer reaches 0:00
4. Alert appears
5. Seat becomes available again

### Test 4: Page Refresh
1. Select seats
2. Refresh page
3. Seats should still be locked (backend maintains state)
4. Timer should resume from current time

## Performance Considerations

### Frontend
- Seat refresh: Every 5 seconds (configurable)
- Timer update: Every 1 second
- Debounced seat selection to prevent double-clicks

### Backend
- Cleanup job: Every 30 seconds
- Database indexes on `show_id`, `status`, `lock_expiry`
- Connection pooling for concurrent requests

### Scalability
- Supports multiple concurrent users
- Kafka events for distributed systems
- Redis caching (ready for implementation)

## Future Enhancements

1. **WebSocket Integration**
   - Real-time seat updates without polling
   - Instant notification when seats are locked/unlocked

2. **Redis Distributed Locking**
   - For multi-instance deployments
   - Faster lock acquisition

3. **Lock Extension**
   - Allow users to extend lock before expiry
   - "Add 5 more minutes" button

4. **Visual Countdown**
   - Progress bar showing time remaining
   - Color changes as time runs out

5. **Seat Recommendations**
   - Suggest best available seats
   - Show seat ratings/reviews

## Configuration Options

```yaml
# Adjust these in application.yml
booking:
  seat-lock-duration-minutes: 10      # Lock duration
  payment-timeout-minutes: 15         # Payment window
  cleanup-expired-locks-interval: 30000  # Cleanup frequency (ms)
```

```typescript
// Adjust in seat-selection.component.ts
const SEAT_REFRESH_INTERVAL = 5000;  // 5 seconds
const TIMER_UPDATE_INTERVAL = 1000;  // 1 second
```

## Troubleshooting

### Seats Not Locking
- Check authentication token
- Verify user has USER role
- Check backend logs for errors

### Timer Not Showing
- Verify lockExpiry is returned from API
- Check browser console for errors
- Ensure component is not destroyed

### Seats Not Refreshing
- Check network tab for API calls
- Verify 5-second interval is running
- Check for JavaScript errors

### Lock Not Expiring
- Verify cleanup job is running (backend logs)
- Check database for expired locks
- Ensure time zones are consistent

## Summary

The seat locking system now provides a production-ready, real-time booking experience:

✅ **Immediate locking** when seats are selected  
✅ **10-minute lock duration** with visible countdown  
✅ **Real-time updates** every 5 seconds  
✅ **Concurrency protection** at database level  
✅ **Automatic cleanup** of expired locks  
✅ **User-friendly** visual indicators and timers  

This implementation prevents the "Alex and Bob" double-booking scenario while providing excellent UX!
