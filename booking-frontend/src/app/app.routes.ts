import { Routes } from '@angular/router';
import { LoginComponent } from './components/login/login.component';
import { RegisterComponent } from './components/register/register.component';
import { MoviesComponent } from './components/movies/movies.component';
import { SeatSelectionComponent } from './components/seat-selection/seat-selection.component';
import { PaymentComponent } from './components/payment/payment.component';
import { BookingConfirmationComponent } from './components/booking-confirmation/booking-confirmation.component';
import { MyBookingsComponent } from './components/my-bookings/my-bookings.component';

export const routes: Routes = [
  { path: '', redirectTo: '/movies', pathMatch: 'full' },
  { path: 'login', component: LoginComponent },
  { path: 'register', component: RegisterComponent },
  { path: 'movies', component: MoviesComponent },
  { path: 'seat-selection/:movieId', component: SeatSelectionComponent },
  { path: 'payment', component: PaymentComponent },
  { path: 'booking-confirmation/:bookingId', component: BookingConfirmationComponent },
  { path: 'my-bookings', component: MyBookingsComponent },
  { path: '**', redirectTo: '/movies' }
];
