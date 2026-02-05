# Seat Status Visual Guide

## Seat Status Colors

The seat booking system uses the following color scheme to indicate seat status:

### 1. **Available Seats** (Gray - #e0e0e0)
- Seats that can be selected and booked
- Hover effect: Changes to purple gradient
- Clickable: Yes

### 2. **Selected Seats** (Purple Gradient - #667eea to #764ba2)
- Seats currently selected by the user
- Scaled up slightly (1.1x)
- Clickable: Yes (to deselect)

### 3. **Booked Seats** (Red - #f44336)
- Seats that have been successfully booked and paid for
- Cannot be selected
- Clickable: No (cursor: not-allowed)

### 4. **Locked Seats** (Orange - #ff9800)
- Seats temporarily locked by another user
- Lock expires after 2 minutes
- Cannot be selected
- Clickable: No (cursor: not-allowed)

## How It Works

1. **Initial Load**: All seats show their current status from the database
2. **Selection**: Click available (gray) seats to select them (turns purple)
3. **Booking**: Click "Proceed to Payment" to create booking
4. **Auto-Lock**: Backend automatically locks selected seats during booking
5. **Payment**: Payment is processed automatically
6. **Confirmation**: Seats are marked as BOOKED in database
7. **Refresh**: Navigate back to seat selection to see updated status (booked seats show in red)

## Current Status in Your Screenshot

Based on your screenshot showing red seats:
- ✅ **Red seats = Successfully booked seats**
- ✅ The system is working correctly
- ✅ Those seats cannot be selected by other users
- ✅ The visual indication is correct

## Testing the System

To verify all statuses are working:

1. **Available (Gray)**: Open any show - unbooked seats appear gray
2. **Selected (Purple)**: Click a gray seat - it turns purple
3. **Booked (Red)**: Complete a booking - those seats turn red (as shown in your screenshot)
4. **Locked (Orange)**: Have two users try to book the same seat simultaneously - one will see it locked in orange

## Real-time Updates

Currently, seat status updates require a page refresh. To see the latest status:
- Navigate away and back to the seat selection page
- Or refresh the browser

Future enhancement: WebSocket integration for real-time updates without refresh.
