import { Component, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterModule } from '@angular/router';
import { BookingService } from '../../services/booking.service';
import { BookingDetails } from '../../models/movie.model';

@Component({
  selector: 'app-booking-confirmation',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './booking-confirmation.component.html',
  styleUrl: './booking-confirmation.component.scss'
})
export class BookingConfirmationComponent implements OnInit {
  booking: BookingDetails | null = null;
  isLoading = true;
  errorMessage = '';
  isProcessingPayment = false;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private bookingService: BookingService
  ) {}

  ngOnInit(): void {
    const bookingId = Number(this.route.snapshot.paramMap.get('bookingId'));
    this.loadBooking(bookingId);
  }

  loadBooking(bookingId: number): void {
    this.bookingService.getBookingById(bookingId).subscribe({
      next: (booking) => {
        this.booking = booking;
        this.isLoading = false;
        if (booking.status === 'PENDING' && booking.paymentId) {
          this.processPayment(booking.paymentId, booking.totalAmount);
        }
      },
      error: () => {
        this.errorMessage = 'Failed to load booking details';
        this.isLoading = false;
      }
    });
  }

  processPayment(paymentId: string, amount: number): void {
    this.isProcessingPayment = true;
    
    this.bookingService.processPayment({
      paymentId,
      amount,
      paymentMethod: 'CARD'
    }).subscribe({
      next: (response) => {
        this.isProcessingPayment = false;
        if (response.success && this.booking) {
          this.booking.status = 'CONFIRMED';
        }
      },
      error: () => {
        this.isProcessingPayment = false;
        this.errorMessage = 'Payment processing failed';
      }
    });
  }
}
