import { Component, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router } from '@angular/router';
import { MovieService } from '../../services/movie.service';
import { BookingService } from '../../services/booking.service';
import { AuthService } from '../../services/auth.service';
import { WebSocketService, SeatUpdateMessage } from '../../services/websocket.service';
import { Movie, Show, Seat } from '../../models/movie.model';
import { Subscription } from 'rxjs';

@Component({
  selector: 'app-seat-selection',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './seat-selection.component.html',
  styleUrl: './seat-selection.component.scss'
})
export class SeatSelectionComponent implements OnInit, OnDestroy {
  movie: Movie | null = null;
  shows: Show[] = [];
  selectedShow: Show | null = null;
  seats: Seat[] = [];
  selectedSeats: Seat[] = [];
  isLoading = true;
  errorMessage = '';
  seatRefreshTimer: any;
  wsSubscription: Subscription | null = null;

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private movieService: MovieService,
    private bookingService: BookingService,
    private authService: AuthService,
    private wsService: WebSocketService
  ) {}

  ngOnInit(): void {
    const movieId = Number(this.route.snapshot.paramMap.get('movieId'));
    this.loadMovieAndShows(movieId);
  }

  ngOnDestroy(): void {
    if (this.seatRefreshTimer) {
      clearInterval(this.seatRefreshTimer);
    }
    if (this.wsSubscription) {
      this.wsSubscription.unsubscribe();
    }
    this.wsService.unsubscribe();
  }

  loadMovieAndShows(movieId: number): void {
    this.movieService.getMovieById(movieId).subscribe({
      next: (movie) => {
        this.movie = movie;
        this.loadShows(movieId);
      },
      error: () => {
        this.errorMessage = 'Failed to load movie details';
        this.isLoading = false;
      }
    });
  }

  loadShows(movieId: number): void {
    this.movieService.getShowsByMovie(movieId).subscribe({
      next: (shows) => {
        this.shows = shows;
        if (shows.length > 0) {
          this.selectShow(shows[0]);
        }
        this.isLoading = false;
      },
      error: () => {
        this.errorMessage = 'Failed to load shows';
        this.isLoading = false;
      }
    });
  }

  selectShow(show: Show): void {
    this.selectedShow = show;
    this.selectedSeats = [];
    const showId = show.showId || show.id;
    if (showId) {
      this.loadSeats(showId);
    }
  }

  loadSeats(showId: number): void {
    this.bookingService.getSeatsForShow(showId).subscribe({
      next: (seats) => {
        this.seats = seats;
        
        // Connect to WebSocket for real-time updates
        this.connectToWebSocket(showId);
      },
      error: () => {
        this.errorMessage = 'Failed to load seats';
      }
    });
  }

  connectToWebSocket(showId: number): void {
    console.log('Attempting to connect to WebSocket for show:', showId);
    
    // Subscribe to WebSocket messages first
    if (this.wsSubscription) {
      this.wsSubscription.unsubscribe();
    }
    
    this.wsSubscription = this.wsService.getMessages().subscribe({
      next: (message: SeatUpdateMessage) => {
        this.handleWebSocketMessage(message);
      },
      error: (error) => {
        console.error('WebSocket message error:', error);
      }
    });
    
    // Try WebSocket connection
    try {
      this.wsService.connect();
      
      // Give it time to connect and subscribe
      setTimeout(() => {
        if (this.wsService.isConnected()) {
          console.log('WebSocket connected, subscribing to show:', showId);
          this.wsService.subscribeToShow(showId);
          console.log('✅ Real-time updates active via WebSocket');
        } else {
          console.warn('WebSocket not connected after 2 seconds, starting polling fallback');
          this.startSeatRefresh(showId);
        }
      }, 2000); // Give more time for connection
      
    } catch (error) {
      console.error('WebSocket connection error:', error);
      // Fallback to polling
      this.startSeatRefresh(showId);
    }
  }

  handleWebSocketMessage(message: SeatUpdateMessage): void {
    if (message.type === 'seatUpdate' && message.data) {
      const update = message.data;
      
      // Find and update the seat in our local array
      const seat = this.seats.find(s => (s.seatId || s.id) === update.seatId);
      if (seat) {
        // Don't update if user has this seat selected
        const isSelected = this.selectedSeats.some(s => 
          (s.seatId || s.id) === update.seatId
        );
        
        if (!isSelected) {
          seat.status = update.status as any;
          seat.lockedByUser = update.userId;
          seat.lockExpiry = update.lockExpiry;
          
          console.log(`🔄 Seat ${update.seatId} updated to ${update.status} in real-time`);
        }
      }
    } else if (message.type === 'connected') {
      console.log('✅ WebSocket connected:', message.message);
    } else if (message.type === 'subscribed') {
      console.log('✅ Subscribed to show:', message.showId);
    }
  }

  startSeatRefresh(showId: number): void {
    // Fallback polling if WebSocket fails
    console.log('Starting polling fallback for show:', showId);
    
    // Clear existing timer
    if (this.seatRefreshTimer) {
      clearInterval(this.seatRefreshTimer);
    }

    // Refresh seat map every 2 seconds as fallback
    this.seatRefreshTimer = setInterval(() => {
      this.bookingService.getSeatsForShow(showId).subscribe({
        next: (seats) => {
          // Update seat statuses while preserving user's selections
          seats.forEach(updatedSeat => {
            const existingSeat = this.seats.find(s => 
              (s.seatId || s.id) === (updatedSeat.seatId || updatedSeat.id)
            );
            if (existingSeat) {
              // Don't update if user has this seat selected
              const isSelected = this.selectedSeats.some(s => 
                (s.seatId || s.id) === (existingSeat.seatId || existingSeat.id)
              );
              if (!isSelected) {
                existingSeat.status = updatedSeat.status;
              }
            }
          });
        },
        error: (error) => {
          console.error('Failed to refresh seats:', error);
        }
      });
    }, 2000); // Refresh every 2 seconds
  }

  toggleSeat(seat: Seat): void {
    if (seat.status !== 'AVAILABLE') return;

    const seatId = seat.seatId || seat.id;
    const index = this.selectedSeats.findIndex(s => (s.seatId || s.id) === seatId);
    
    if (index > -1) {
      // Deselect seat
      this.selectedSeats.splice(index, 1);
    } else {
      // Select seat (no locking yet, just visual selection)
      this.selectedSeats.push(seat);
    }
  }

  isSeatSelected(seat: Seat): boolean {
    const seatId = seat.seatId || seat.id;
    return this.selectedSeats.some(s => (s.seatId || s.id) === seatId);
  }

  getSeatClass(seat: Seat): string {
    if (this.isSeatSelected(seat)) return 'selected';
    return seat.status.toLowerCase();
  }

  getUniqueRows(): string[] {
    return [...new Set(this.seats.map(s => s.rowNumber))].sort();
  }

  getSeatsInRow(row: string): Seat[] {
    return this.seats.filter(s => s.rowNumber === row).sort((a, b) => a.seatNumber - b.seatNumber);
  }

  getTotalAmount(): number {
    if (!this.selectedShow) return 0;
    return this.selectedSeats.length * this.selectedShow.price;
  }

  proceedToPayment(): void {
    if (!this.authService.isLoggedIn()) {
      this.router.navigate(['/login']);
      return;
    }

    if (this.selectedSeats.length === 0) {
      this.errorMessage = 'Please select at least one seat';
      return;
    }

    if (!this.selectedShow) return;

    const showId = this.selectedShow.showId || this.selectedShow.id;
    const seatIds = this.selectedSeats.map(s => s.seatId || s.id!);
    
    if (!showId) return;

    // Navigate to payment page with selected seats
    // The payment page will lock the seats
    this.router.navigate(['/payment'], {
      state: {
        showId: showId,
        seatIds: seatIds,
        movieTitle: this.movie?.title,
        showTime: this.selectedShow.showTime,
        totalAmount: this.getTotalAmount(),
        selectedSeats: this.selectedSeats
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
}
