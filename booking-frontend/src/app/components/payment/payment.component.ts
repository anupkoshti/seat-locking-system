import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { BookingService } from '../../services/booking.service';
import { AuthService } from '../../services/auth.service';

@Component({
  selector: 'app-payment',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './payment.component.html',
  styleUrl: './payment.component.scss'
})
export class PaymentComponent implements OnInit, OnDestroy {
  showId: number = 0;
  seatIds: number[] = [];
  movieTitle: string = '';
  showTime: string = '';
  totalAmount: number = 0;
  selectedSeats: any[] = [];
  
  paymentMethod: 'card' | 'upi' | 'qr' = 'card';
  
  // Card details
  cardNumber: string = '';
  cardName: string = '';
  expiryDate: string = '';
  cvv: string = '';
  
  // UPI details
  upiId: string = '';
  
  // Lock timer
  lockExpiry: Date | null = null;
  timeRemaining: number = 600; // Default to 10 minutes (600 seconds)
  lockTimer: any;
  
  isProcessing: boolean = false;
  errorMessage: string = '';
  seatsLocked: boolean = false;

  constructor(
    private router: Router,
    private bookingService: BookingService,
    private authService: AuthService
  ) {
    const navigation = this.router.getCurrentNavigation();
    const state = navigation?.extras.state as any;
    
    if (state) {
      this.showId = state.showId;
      this.seatIds = state.seatIds;
      this.movieTitle = state.movieTitle;
      this.showTime = state.showTime;
      this.totalAmount = state.totalAmount;
      this.selectedSeats = state.selectedSeats;
    }
  }

  ngOnInit(): void {
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }

    if (!this.showId || this.seatIds.length === 0) {
      this.router.navigate(['/movies']);
      return;
    }

    // Lock seats when payment page loads
    this.lockSeats();
  }

  ngOnDestroy(): void {
    if (this.lockTimer) {
      clearInterval(this.lockTimer);
    }
  }

  lockSeats(): void {
    this.bookingService.lockSeats({
      showId: this.showId,
      seatIds: this.seatIds
    }).subscribe({
      next: (response) => {
        console.log('Lock response:', response);
        
        if (response.success) {
          this.seatsLocked = true;
          
          // Use lockDurationSeconds if available (most reliable)
          if (response.lockDurationSeconds) {
            this.lockExpiry = new Date(Date.now() + response.lockDurationSeconds * 1000);
            this.timeRemaining = response.lockDurationSeconds;
            console.log('Using lockDurationSeconds:', response.lockDurationSeconds);
            console.log('Lock expiry set to:', this.lockExpiry);
            this.startLockTimer();
          } 
          // Try to parse lockExpiry if available
          else if (response.lockExpiry) {
            let expiryDate: Date;
            
            if (Array.isArray(response.lockExpiry)) {
              // LocalDateTime from Java: [year, month, day, hour, minute, second, nano]
              const [year, month, day, hour, minute, second] = response.lockExpiry;
              expiryDate = new Date(year, month - 1, day, hour, minute, second);
              console.log('Parsed array date:', expiryDate);
            } else if (typeof response.lockExpiry === 'string') {
              expiryDate = new Date(response.lockExpiry);
              console.log('Parsed string date:', expiryDate);
            } else {
              expiryDate = new Date(response.lockExpiry);
              console.log('Parsed date:', expiryDate);
            }
            
            if (!isNaN(expiryDate.getTime())) {
              this.lockExpiry = expiryDate;
              const now = new Date().getTime();
              this.timeRemaining = Math.max(0, Math.floor((expiryDate.getTime() - now) / 1000));
              console.log('Lock expiry set to:', this.lockExpiry);
              console.log('Time remaining:', this.timeRemaining, 'seconds');
              this.startLockTimer();
            } else {
              // Fallback
              this.lockExpiry = new Date(Date.now() + 10 * 60 * 1000);
              this.timeRemaining = 600;
              console.log('Invalid date, using 10 minute fallback');
              this.startLockTimer();
            }
          } 
          // Final fallback
          else {
            this.lockExpiry = new Date(Date.now() + 10 * 60 * 1000);
            this.timeRemaining = 600;
            console.log('No expiry info, using 10 minute fallback');
            this.startLockTimer();
          }
          
          console.log('Seats locked for payment, timer started');
        } else {
          this.errorMessage = 'Failed to lock seats. They may have been taken by another user.';
          setTimeout(() => this.router.navigate(['/movies']), 3000);
        }
      },
      error: (error) => {
        console.error('Failed to lock seats:', error);
        this.errorMessage = 'Failed to lock seats. Please try again.';
        setTimeout(() => this.router.navigate(['/movies']), 3000);
      }
    });
  }

  startLockTimer(): void {
    if (this.lockTimer) {
      clearInterval(this.lockTimer);
    }

    // Calculate initial time remaining
    if (this.lockExpiry) {
      const now = new Date().getTime();
      const expiry = this.lockExpiry.getTime();
      this.timeRemaining = Math.max(0, Math.floor((expiry - now) / 1000));
      console.log('Timer started. Time remaining:', this.timeRemaining, 'seconds');
    }

    this.lockTimer = setInterval(() => {
      if (this.lockExpiry) {
        const now = new Date().getTime();
        const expiry = this.lockExpiry.getTime();
        this.timeRemaining = Math.max(0, Math.floor((expiry - now) / 1000));

        if (this.timeRemaining <= 0) {
          clearInterval(this.lockTimer);
          this.handleLockExpiry();
        }
      }
    }, 1000);
  }

  handleLockExpiry(): void {
    this.errorMessage = 'Your payment time has expired. Please select seats again.';
    setTimeout(() => this.router.navigate(['/movies']), 3000);
  }

  formatTimeRemaining(): string {
    if (!this.timeRemaining || this.timeRemaining < 0) {
      return '0:00';
    }
    const minutes = Math.floor(this.timeRemaining / 60);
    const seconds = this.timeRemaining % 60;
    return `${minutes}:${seconds.toString().padStart(2, '0')}`;
  }

  selectPaymentMethod(method: 'card' | 'upi' | 'qr'): void {
    this.paymentMethod = method;
  }

  processPayment(): void {
    if (!this.seatsLocked) {
      this.errorMessage = 'Seats are not locked. Please try again.';
      return;
    }

    // Validate payment details based on method
    if (this.paymentMethod === 'card') {
      if (!this.cardNumber || !this.cardName || !this.expiryDate || !this.cvv) {
        this.errorMessage = 'Please fill in all card details';
        return;
      }
    } else if (this.paymentMethod === 'upi') {
      if (!this.upiId) {
        this.errorMessage = 'Please enter UPI ID';
        return;
      }
    }

    this.isProcessing = true;
    this.errorMessage = '';

    // Create booking first
    this.bookingService.createBooking({
      showId: this.showId,
      seatIds: this.seatIds
    }).subscribe({
      next: (booking) => {
        if (booking.success && booking.paymentId) {
          // Process payment
          this.bookingService.processPayment({
            paymentId: booking.paymentId,
            amount: this.totalAmount,
            paymentMethod: this.paymentMethod
          }).subscribe({
            next: (paymentResponse) => {
              this.isProcessing = false;
              if (paymentResponse.success) {
                // Navigate to confirmation
                this.router.navigate(['/booking-confirmation', booking.bookingId]);
              } else {
                this.errorMessage = paymentResponse.message || 'Payment failed. Please try again.';
              }
            },
            error: () => {
              this.isProcessing = false;
              this.errorMessage = 'Payment processing failed. Please try again.';
            }
          });
        } else {
          this.isProcessing = false;
          this.errorMessage = 'Failed to create booking. Please try again.';
        }
      },
      error: () => {
        this.isProcessing = false;
        this.errorMessage = 'Failed to create booking. Please try again.';
      }
    });
  }

  formatShowTime(showTime: string): string {
    const date = new Date(showTime);
    return date.toLocaleString('en-US', {
      weekday: 'short',
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  }

  getSeatNumbers(): string {
    return this.selectedSeats.map(s => `${s.rowNumber}${s.seatNumber}`).join(', ');
  }

  cancelPayment(): void {
    if (confirm('Are you sure you want to cancel? Your seats will be released.')) {
      this.router.navigate(['/movies']);
    }
  }
}
