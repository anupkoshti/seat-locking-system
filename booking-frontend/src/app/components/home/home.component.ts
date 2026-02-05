import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterModule } from '@angular/router';

@Component({
  selector: 'app-home',
  standalone: true,
  imports: [CommonModule, RouterModule],
  templateUrl: './home.component.html',
  styleUrl: './home.component.scss'
})
export class HomeComponent {
  features = [
    {
      icon: '🎬',
      title: 'Browse Movies',
      description: 'Explore a wide selection of latest movies'
    },
    {
      icon: '🪑',
      title: 'Select Seats',
      description: 'Choose your preferred seats with real-time availability'
    },
    {
      icon: '💳',
      title: 'Secure Payment',
      description: 'Safe and secure payment processing'
    },
    {
      icon: '📱',
      title: 'Instant Booking',
      description: 'Get instant confirmation for your bookings'
    }
  ];
}
