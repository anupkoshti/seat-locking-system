export interface Movie {
  id: number;
  title: string;
  description: string;
  durationMinutes: number;
  genre: string;
  rating: string;
  posterUrl: string;
  createdAt?: string;
  updatedAt?: string;
}

export interface Show {
  showId: number;
  id?: number; // Alias for showId
  movieId?: number;
  movieTitle?: string;
  theaterId?: number;
  theaterName?: string;
  theaterLocation?: string;
  showTime: string;
  price: number;
  availableSeats?: number;
  totalSeats?: number;
  createdAt?: string;
}

export interface Seat {
  seatId: number;
  id?: number; // Alias for seatId
  theaterId?: number;
  rowNumber: string;
  seatNumber: number;
  seatType: string;
  status: 'AVAILABLE' | 'LOCKED' | 'BOOKED';
  lockedByUser?: string;
  lockExpiry?: string;
  expired?: boolean;
}

export interface SeatLockRequest {
  showId: number;
  seatIds: number[];
}

export interface SeatLockResponse {
  success: boolean;
  message: string;
  lockedSeats?: Seat[];
  lockExpiry?: string;
  correlationId?: string;
  lockDurationSeconds?: number;
}

export interface BookingRequest {
  showId: number;
  seatIds: number[];
}

export interface BookingResponse {
  success: boolean;
  message: string;
  bookingId: number;
  bookingReference: string;
  totalAmount: number;
  paymentId?: string;
  paymentExpiry?: string;
  bookedSeats?: Seat[];
  correlationId?: string;
}

export interface BookingDetails {
  id: number;
  userId: string;
  show: Show;
  totalAmount: number;
  status: 'PENDING' | 'CONFIRMED' | 'CANCELLED' | 'EXPIRED';
  paymentId?: string;
  bookingReference: string;
  bookingSeats: BookingSeat[];
  createdAt: string;
  updatedAt: string;
}

export interface BookingSeat {
  id: number;
  seat: Seat;
  booking: any;
}

export interface PaymentRequest {
  paymentId: string;
  amount: number;
  paymentMethod: string;
}

export interface PaymentResponse {
  success: boolean;
  message: string;
  paymentId: string;
  bookingReference: string;
}
