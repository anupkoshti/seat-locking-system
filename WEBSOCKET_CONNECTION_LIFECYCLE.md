# WebSocket Connection Lifecycle

## When is the WebSocket Connection Created?

The WebSocket connection is created **when a user opens the seat selection page**, NOT when they click "Proceed to Payment".

---

## Complete WebSocket Lifecycle

### 🎬 PHASE 1: User Navigates to Seat Selection Page

**Step 1: User Clicks on a Movie/Show**
```
User Journey:
Home → Movies → Select Movie → Select Show → Seat Selection Page
```

**Step 2: Seat Selection Component Loads**
```typescript
Location: seat-selection.component.ts
Trigger: ngOnInit() lifecycle hook
```

```typescript
ngOnInit(): void {
  const movieId = Number(this.route.snapshot.paramMap.get('movieId'));
  this.loadMovieAndShows(movieId);
}

loadMovieAndShows(movieId: number): void {
  this.movieService.getMovieById(movieId).subscribe({
    next: (movie) => {
      this.movie = movie;
      this.loadShows(movieId);
    }
  });
}

loadShows(movieId: number): void {
  this.movieService.getShowsByMovie(movieId).subscribe({
    next: (shows) => {
      this.shows = shows;
      if (shows.length > 0) {
        this.selectShow(shows[0]); // Select first show by default
      }
    }
  });
}

selectShow(show: Show): void {
  this.selectedShow = show;
  this.selectedSeats = [];
  const showId = show.showId || show.id;
  if (showId) {
    this.loadSeats(showId); // Load seats for this show
  }
}
```

**Step 3: Load Seats and Connect to WebSocket**
```typescript
loadSeats(showId: number): void {
  // First, fetch current seat status from API
  this.bookingService.getSeatsForShow(showId).subscribe({
    next: (seats) => {
      this.seats = seats;
      
      // NOW connect to WebSocket for real-time updates
      this.connectToWebSocket(showId); // ← WebSocket connection starts here!
    }
  });
}
```

---

### 🔌 PHASE 2: WebSocket Connection Establishment

**Step 4: Connect to WebSocket**
```typescript
Location: seat-selection.component.ts
Method: connectToWebSocket()
```

```typescript
connectToWebSocket(showId: number): void {
  console.log('Attempting to connect to WebSocket for show:', showId);
  
  // Subscribe to WebSocket messages first
  this.wsSubscription = this.wsService.getMessages().subscribe({
    next: (message: SeatUpdateMessage) => {
      this.handleWebSocketMessage(message);
    }
  });
  
  // Connect to WebSocket server
  this.wsService.connect(); // ← Actual connection happens here
  
  // Wait for connection, then subscribe to show
  setTimeout(() => {
    if (this.wsService.isConnected()) {
      this.wsService.subscribeToShow(showId);
      console.log('✅ Real-time updates active via WebSocket');
    } else {
      console.warn('WebSocket not connected, falling back to polling');
      this.startSeatRefresh(showId);
    }
  }, 2000);
}
```

**Step 5: WebSocket Service Creates Connection**
```typescript
Location: websocket.service.ts
Method: connect()
```

```typescript
connect(): void {
  if (this.socket && this.socket.readyState === WebSocket.OPEN) {
    console.log('WebSocket already connected');
    return;
  }

  // Build WebSocket URL
  const wsUrl = 'ws://localhost:8080/ws/seat-updates';
  console.log('Connecting to WebSocket:', wsUrl);

  try {
    // Create WebSocket connection
    this.socket = new WebSocket(wsUrl); // ← Browser creates WebSocket
    
    // Set up event handlers
    this.socket.onopen = () => {
      console.log('✅ WebSocket connected successfully');
      this.reconnectAttempts = 0;
    };
    
    this.socket.onmessage = (event) => {
      const message = JSON.parse(event.data);
      console.log('📨 WebSocket message received:', message);
      this.messageSubject.next(message);
    };
    
    this.socket.onerror = (error) => {
      console.error('❌ WebSocket error:', error);
    };
    
    this.socket.onclose = () => {
      console.log('🔌 WebSocket disconnected');
      this.socket = null;
      this.attemptReconnect();
    };
    
  } catch (error) {
    console.error('Failed to create WebSocket connection:', error);
  }
}
```

---

### 🤝 PHASE 3: WebSocket Handshake (Backend)

**Step 6: Backend Receives WebSocket Connection**
```java
Location: SeatUpdateWebSocketHandler.java
Method: afterConnectionEstablished()
```

```java
@Override
public void afterConnectionEstablished(WebSocketSession session) throws Exception {
    log.info("WebSocket connection established: {}", session.getId());
    
    // Send welcome message to client
    session.sendMessage(new TextMessage(
        "{\"type\":\"connected\",\"message\":\"Connected to seat updates\"}"
    ));
}
```

**Browser Console Output:**
```
Connecting to WebSocket: ws://localhost:8080/ws/seat-updates
✅ WebSocket connected successfully
📨 WebSocket message received: {type: "connected", message: "Connected to seat updates"}
```

---

### 📡 PHASE 4: Subscribe to Show

**Step 7: Frontend Subscribes to Specific Show**
```typescript
Location: websocket.service.ts
Method: subscribeToShow()
```

```typescript
subscribeToShow(showId: number): void {
  this.currentShowId = showId;
  
  if (!this.socket || this.socket.readyState !== WebSocket.OPEN) {
    console.log('WebSocket not connected, connecting first...');
    this.connect();
    return;
  }

  // Send subscription message to backend
  const message = {
    type: 'subscribe',
    showId: showId
  };

  this.socket.send(JSON.stringify(message)); // ← Send to backend
  console.log('📤 Subscribed to show:', showId);
}
```

**WebSocket Message Sent:**
```json
{
  "type": "subscribe",
  "showId": 1
}
```

**Step 8: Backend Handles Subscription**
```java
Location: SeatUpdateWebSocketHandler.java
Method: handleTextMessage()
```

```java
@Override
protected void handleTextMessage(WebSocketSession session, TextMessage message) {
    try {
        // Parse subscription message
        Map<String, Object> payload = objectMapper.readValue(
            message.getPayload(), 
            Map.class
        );
        
        String type = (String) payload.get("type");
        
        if ("subscribe".equals(type)) {
            Long showId = ((Number) payload.get("showId")).longValue();
            
            // Add session to show's subscriber list
            subscribeToShow(session, showId);
            
            log.info("Session {} subscribed to show {}", session.getId(), showId);
            
            // Send confirmation to client
            session.sendMessage(new TextMessage(
                String.format("{\"type\":\"subscribed\",\"showId\":%d}", showId)
            ));
        }
    } catch (Exception e) {
        log.error("Error handling WebSocket message", e);
    }
}

private void subscribeToShow(WebSocketSession session, Long showId) {
    // Remove from previous show if any
    unsubscribeFromShow(session);
    
    // Add to new show's subscriber set
    showSubscriptions
        .computeIfAbsent(showId, k -> new CopyOnWriteArraySet<>())
        .add(session);
    
    sessionToShow.put(session.getId(), showId);
}
```

**Backend State After Subscription:**
```java
// In-memory data structure
showSubscriptions = {
  1: [session-abc123, session-def456, session-ghi789],  // 3 users viewing show 1
  2: [session-jkl012],                                   // 1 user viewing show 2
  3: []                                                  // No users viewing show 3
}

sessionToShow = {
  "session-abc123": 1,  // User A viewing show 1
  "session-def456": 1,  // User B viewing show 1
  "session-ghi789": 1,  // User C viewing show 1
  "session-jkl012": 2   // User D viewing show 2
}
```

**Browser Console Output:**
```
📤 Subscribed to show: 1
📨 WebSocket message received: {type: "subscribed", showId: 1}
✅ Subscribed to show: 1
✅ Real-time updates active via WebSocket
```

---

### 🎯 PHASE 5: WebSocket is Now Active

**At this point:**
- ✅ WebSocket connection is established
- ✅ User is subscribed to show 1
- ✅ Backend knows this user wants updates for show 1
- ✅ User will receive real-time updates when seats are locked

**Connection State:**
```
Browser (User B)
    ↕ WebSocket (persistent connection)
Backend (Spring Boot)
    ↕ Redis Pub/Sub (listening to "seat-updates:1")
```

---

### 📨 PHASE 6: Receiving Updates (When User A Locks Seat)

**Step 9: User A Locks a Seat**
```
User A clicks "Proceed to Payment"
    ↓
Backend locks seat in database
    ↓
Backend publishes to Redis: "seat-updates:1"
    ↓
WebSocket handler receives from Redis
    ↓
WebSocket handler broadcasts to all sessions subscribed to show 1
    ↓
User B's browser receives message via WebSocket
    ↓
User B's UI updates (seat turns orange)
```

**User B's Browser Receives:**
```typescript
handleWebSocketMessage(message: SeatUpdateMessage): void {
  if (message.type === 'seatUpdate' && message.data) {
    const update = message.data;
    
    // Find and update the seat
    const seat = this.seats.find(s => s.seatId === update.seatId);
    if (seat) {
      seat.status = update.status;  // "LOCKED"
      seat.lockedByUser = update.userId;
      
      console.log(`🔄 Seat ${update.seatId} updated to ${update.status} in real-time`);
      // UI automatically updates (Angular change detection)
    }
  }
}
```

---

### 🔚 PHASE 7: WebSocket Disconnection

**When Does WebSocket Disconnect?**

**Scenario 1: User Navigates Away**
```typescript
Location: seat-selection.component.ts
Method: ngOnDestroy()
```

```typescript
ngOnDestroy(): void {
  // Clean up when component is destroyed
  if (this.seatRefreshTimer) {
    clearInterval(this.seatRefreshTimer);
  }
  
  if (this.wsSubscription) {
    this.wsSubscription.unsubscribe();
  }
  
  // Unsubscribe from show (but keep connection alive)
  this.wsService.unsubscribe();
}
```

**Scenario 2: User Closes Browser Tab**
```
Browser automatically closes WebSocket connection
    ↓
Backend receives onClose event
    ↓
Backend removes session from subscriber list
```

```java
@Override
public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
    log.info("WebSocket connection closed: {} with status {}", 
             session.getId(), status);
    
    // Remove from all subscriptions
    unsubscribeFromShow(session);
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
```

**Scenario 3: Network Failure**
```
Connection drops
    ↓
Frontend detects disconnection (onclose event)
    ↓
Automatic reconnection with exponential backoff
    ↓
Reconnects and re-subscribes to show
```

---

## Timeline Visualization

```
T=0s     User navigates to seat selection page
         │
T=0.5s   Component loads, fetches movie data
         │
T=1s     Fetches show data
         │
T=1.5s   Fetches seat data (HTTP GET /api/seats/1)
         │
T=2s     ┌─────────────────────────────────────┐
         │ WebSocket Connection Starts         │
         │                                     │
         │ 1. Create WebSocket                 │
         │    ws://localhost:8080/ws/seat-updates
         │                                     │
T=2.1s   │ 2. Handshake (HTTP → WebSocket)    │
         │                                     │
T=2.2s   │ 3. Connection established           │
         │    Backend: afterConnectionEstablished()
         │                                     │
T=2.3s   │ 4. Send welcome message             │
         │    {type: "connected"}              │
         │                                     │
T=2.4s   │ 5. Frontend subscribes to show      │
         │    {type: "subscribe", showId: 1}   │
         │                                     │
T=2.5s   │ 6. Backend confirms subscription    │
         │    {type: "subscribed", showId: 1}  │
         │                                     │
         └─────────────────────────────────────┘
         
T=2.6s   ✅ WebSocket Active & Subscribed
         │
         │ (Connection stays open)
         │
         ▼
         
T=30s    User A locks seat
         │
T=30.1s  📨 WebSocket message received
         │    {type: "seatUpdate", data: {...}}
         │
T=30.2s  🔄 UI updates (seat turns orange)
         
         │ (Connection stays open)
         │
         ▼
         
T=5min   User navigates away
         │
         🔌 WebSocket disconnects
         Backend removes from subscriber list
```

---

## Key Points

### When WebSocket Connects:
✅ **When user opens seat selection page** (not when they lock seats)
✅ **Before any seat locking happens**
✅ **Stays connected while user is on the page**

### Why Connect Early:
✅ **Ready to receive updates** - Already listening when others lock seats
✅ **No delay** - Don't wait until someone locks a seat
✅ **Persistent connection** - Reused for all updates

### Connection Lifecycle:
```
1. User opens seat selection page
2. WebSocket connects
3. User subscribes to show
4. Connection stays open
5. Receives updates in real-time
6. User navigates away
7. WebSocket disconnects
```

### Multiple Users:
```
User A opens seat selection → WebSocket connects → Subscribes to show 1
User B opens seat selection → WebSocket connects → Subscribes to show 1
User C opens seat selection → WebSocket connects → Subscribes to show 1

Now all 3 users are connected and subscribed to show 1.

When User A locks a seat:
- Backend publishes to Redis
- WebSocket handler broadcasts to all 3 users
- User B and C see the update instantly
```

---

## Summary

**WebSocket connection is created:**
- ✅ When user opens seat selection page
- ✅ In `loadSeats()` method after fetching seat data
- ✅ Before any seat locking happens
- ✅ Stays open for the entire session

**NOT created:**
- ❌ When user clicks "Proceed to Payment"
- ❌ When seat is locked
- ❌ When payment is processed

The WebSocket is **proactive** - it connects early so it's ready to receive updates from other users in real-time! 🚀
