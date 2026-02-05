# Updated Payment Flow - Seat Locking on Payment Page

## Overview
The seat locking mechanism has been updated to lock seats only when the user reaches the payment page, not during seat selection. This provides a better user experience by allowing users to browse and select seats freely.

## New User Flow

### 1. Seat Selection Page
**What happens:**
- User browses available seats
- User clicks to select/deselect seats (visual selection only)
- No API calls for locking
- No timer displayed
- User can freely change their selection

**User Experience:**
- Fast and responsive seat selection
- No pressure from countdown timer
- Can take time to decide on seats
- Selected seats shown in purple (visual only)

### 2. Proceed to Payment Button
**What happens:**
- User clicks "Proceed to Payment"
- Navigation to `/payment` page with seat data
- Seat data passed via router state:
  - showId
  - seatIds
  - movieTitle
  - showTime
  - totalAmount
  - selectedSeats

### 3. Payment Page Load
**What happens:**
- Payment page loads
- Immediately calls lock API for selected seats
- 10-minute countdown timer starts
- Payment options displayed

**API Call:**
```typescript
POST /api/seats/lock
{
  "showId": 1,
  "seatIds": [12, 13, 14]
}

Response:
{
  "success": true,
  "lockExpiry": "2026-02-06T02:10:00",
  "lockDurationSeconds": 600
}
```

**If Lock Fails:**
- Error message: "Failed to lock seats. They may have been taken by another user."
- Auto-redirect to movies page after 3 seconds

### 4. Payment Page Features

#### Booking Summary (Left Panel)
- Movie title
- Show time
- Seat numbers (e.g., "F3, F4, F5")
- Number of seats
- Total amount

#### Payment Methods (Right Panel)
Three payment options:

**1. Card Payment**
- Card number input
- Cardholder name
- Expiry date (MM/YY)
- CVV

**2. UPI Payment**
- UPI ID input (e.g., yourname@upi)
- Supports: Google Pay, PhonePe, Paytm, etc.

**3. QR Code Payment**
- Display QR code placeholder
- User scans with any UPI app
- Amount displayed on QR

#### Timer Display
- Prominent orange banner at top
- Shows: "Complete payment within: 9:45"
- Pulsing animation to draw attention
- Updates every second

#### Action Buttons
- **Cancel**: Releases seats and returns to movies
- **Pay**: Processes payment and creates booking

### 5. Payment Processing

**Step 1: Create Booking**
```typescript
POST /api/bookings
{
  "showId": 1,
  "seatIds": [12, 13, 14]
}

Response:
{
  "success": true,
  "bookingId": 123,
  "paymentId": "PAY123ABC",
  "totalAmount": 750
}
```

**Step 2: Process Payment**
```typescript
POST /api/payments/process
{
  "paymentId": "PAY123ABC",
  "amount": 750,
  "paymentMethod": "card"
}

Response:
{
  "success": true,
  "bookingReference": "BMS1738789200"
}
```

**Step 3: Navigate to Confirmation**
- Redirect to `/booking-confirmation/:bookingId`
- Display booking details and QR code

### 6. Lock Expiry Handling

**If timer reaches 0:00:**
- Error message: "Your payment time has expired"
- Seats automatically released by backend cleanup job
- Auto-redirect to movies page after 3 seconds

**Backend Cleanup:**
- Runs every 30 seconds
- Releases locks older than 10 minutes
- Publishes Kafka events for expired locks

## Comparison: Old vs New Flow

### Old Flow (Immediate Locking)
```
1. User clicks seat → API call to lock → Seat locked
2. Timer starts immediately (10 minutes)
3. User selects more seats → More API calls
4. User clicks "Proceed to Payment" → Direct to confirmation
5. Timer pressure during seat selection
```

**Issues:**
- Too many API calls during selection
- Timer pressure while browsing
- Seats locked even if user is just exploring
- Poor UX for indecisive users

### New Flow (Lock on Payment)
```
1. User clicks seat → Visual selection only (no API)
2. User selects more seats → Still no API calls
3. User clicks "Proceed to Payment" → Navigate to payment page
4. Payment page loads → API call to lock all seats
5. Timer starts (10 minutes)
6. User completes payment
```

**Benefits:**
- ✅ No API calls during seat browsing
- ✅ No timer pressure during selection
- ✅ Seats only locked when user is ready to pay
- ✅ Better UX for exploring options
- ✅ Reduced server load
- ✅ Single lock API call for all seats

## Technical Implementation

### Frontend Changes

**1. Seat Selection Component**
```typescript
// Old: Lock on click
toggleSeat(seat) {
  if (selected) {
    unlockSeat(seat); // API call
  } else {
    lockSeat(seat); // API call
  }
}

// New: Visual selection only
toggleSeat(seat) {
  if (selected) {
    selectedSeats.splice(index, 1); // No API
  } else {
    selectedSeats.push(seat); // No API
  }
}
```

**2. Proceed to Payment**
```typescript
proceedToPayment() {
  // Navigate with seat data
  router.navigate(['/payment'], {
    state: {
      showId, seatIds, movieTitle, 
      showTime, totalAmount, selectedSeats
    }
  });
}
```

**3. Payment Component**
```typescript
ngOnInit() {
  // Lock seats when page loads
  this.lockSeats();
}

lockSeats() {
  bookingService.lockSeats({
    showId: this.showId,
    seatIds: this.seatIds
  }).subscribe(response => {
    if (response.success) {
      this.startLockTimer();
    } else {
      // Handle failure
    }
  });
}
```

### Backend (No Changes Needed)
- Existing lock API works perfectly
- 10-minute lock duration configured
- Cleanup job handles expired locks
- Pessimistic locking prevents race conditions

## User Experience Scenarios

### Scenario 1: Happy Path
```
1. User browses movies → Selects "Inception"
2. User views seat map → Selects seats F3, F4, F5
3. User clicks "Proceed to Payment"
4. Payment page loads → Seats locked (10:00 timer)
5. User enters card details
6. User clicks "Pay" → Payment successful
7. Confirmation page with booking details
```

### Scenario 2: Seats Taken During Selection
```
1. User A selects seats F3, F4 (not locked yet)
2. User B also selects F3, F4 (not locked yet)
3. User A clicks "Proceed to Payment" first
4. Payment page locks F3, F4 for User A
5. User B clicks "Proceed to Payment"
6. Payment page fails to lock F3, F4
7. Error: "Seats taken by another user"
8. User B redirected to select different seats
```

### Scenario 3: Payment Timeout
```
1. User selects seats and proceeds to payment
2. Seats locked (10:00 timer)
3. User gets distracted, doesn't complete payment
4. Timer reaches 0:00
5. Error: "Payment time expired"
6. Seats automatically released
7. User redirected to movies page
```

### Scenario 4: User Cancels Payment
```
1. User selects seats and proceeds to payment
2. Seats locked (10:00 timer)
3. User clicks "Cancel" button
4. Confirmation: "Are you sure?"
5. User confirms cancellation
6. Seats released immediately
7. User redirected to movies page
```

## Configuration

### Lock Duration
```yaml
# application.yml
booking:
  seat-lock-duration-minutes: 10
  payment-timeout-minutes: 15
  cleanup-expired-locks-interval: 30000
```

### Frontend Timer
```typescript
// payment.component.ts
startLockTimer() {
  setInterval(() => {
    this.timeRemaining = calculateRemaining();
    if (this.timeRemaining <= 0) {
      this.handleLockExpiry();
    }
  }, 1000); // Update every second
}
```

## Testing Checklist

- [ ] Select seats without locking
- [ ] Proceed to payment locks seats
- [ ] Timer displays correctly (10:00)
- [ ] Timer counts down properly
- [ ] Card payment form works
- [ ] UPI payment form works
- [ ] QR code displays
- [ ] Payment processing works
- [ ] Lock expires after 10 minutes
- [ ] Cancel button releases seats
- [ ] Concurrent users handled correctly
- [ ] Error messages display properly
- [ ] Navigation flows correctly

## Benefits Summary

### For Users
- ✅ No pressure while browsing seats
- ✅ Can take time to decide
- ✅ Clear payment deadline (10 minutes)
- ✅ Multiple payment options
- ✅ Visual feedback throughout

### For System
- ✅ Reduced API calls (1 instead of N)
- ✅ Less database load
- ✅ Simpler state management
- ✅ Better concurrency handling
- ✅ Clearer separation of concerns

### For Business
- ✅ Better conversion rates (less abandonment)
- ✅ Reduced server costs
- ✅ Improved user satisfaction
- ✅ Professional payment experience
- ✅ Industry-standard flow

## Next Steps

1. Test the new flow thoroughly
2. Monitor lock expiry rates
3. Adjust timer duration if needed
4. Add analytics tracking
5. Implement actual payment gateway integration
6. Add payment retry logic
7. Implement WebSocket for real-time updates

This new flow provides a much better user experience while maintaining robust concurrency control!
