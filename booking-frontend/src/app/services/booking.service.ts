import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { 
  Seat, 
  SeatLockRequest, 
  SeatLockResponse, 
  BookingRequest, 
  BookingResponse,
  BookingDetails,
  PaymentRequest,
  PaymentResponse 
} from '../models/movie.model';
import { environment } from '../../environments/environment';

@Injectable({
  providedIn: 'root'
})
export class BookingService {
  private readonly SEAT_API_URL = `${environment.apiUrl}/seats`;
  private readonly BOOKING_API_URL = `${environment.apiUrl}/bookings`;
  private readonly PAYMENT_API_URL = `${environment.apiUrl}/payments`;

  constructor(private http: HttpClient) {}

  getSeatsForShow(showId: number): Observable<Seat[]> {
    return this.http.get<Seat[]>(`${this.SEAT_API_URL}/${showId}`);
  }

  lockSeats(request: SeatLockRequest): Observable<SeatLockResponse> {
    return this.http.post<SeatLockResponse>(`${this.SEAT_API_URL}/lock`, request);
  }

  unlockSeats(showId: number, seatIds: number[]): Observable<any> {
    return this.http.post(`${this.SEAT_API_URL}/unlock`, { showId, seatIds });
  }

  createBooking(request: BookingRequest): Observable<BookingResponse> {
    return this.http.post<BookingResponse>(this.BOOKING_API_URL, request);
  }

  getUserBookings(): Observable<BookingDetails[]> {
    return this.http.get<BookingDetails[]>(`${this.BOOKING_API_URL}/my-bookings`);
  }

  getBookingById(id: number): Observable<BookingDetails> {
    return this.http.get<BookingDetails>(`${this.BOOKING_API_URL}/${id}`);
  }

  processPayment(request: PaymentRequest): Observable<PaymentResponse> {
    return this.http.post<PaymentResponse>(`${this.PAYMENT_API_URL}/process`, request);
  }
}
