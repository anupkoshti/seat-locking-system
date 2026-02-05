import { Injectable } from '@angular/core';
import { Subject, Observable } from 'rxjs';
import { environment } from '../../environments/environment';

export interface SeatUpdateMessage {
  type: string;
  data?: {
    showId: number;
    seatId: number;
    status: string;
    userId: string;
    lockExpiry?: string;
    timestamp: number;
  };
  showId?: number;
  message?: string;
}

/**
 * WebSocket Service for Real-Time Seat Updates
 * 
 * Connects to backend WebSocket endpoint and receives
 * instant seat status updates via Redis Pub/Sub
 * 
 * Latency: < 100ms (vs 5 seconds with polling)
 */
@Injectable({
  providedIn: 'root'
})
export class WebSocketService {
  private socket: WebSocket | null = null;
  private messageSubject = new Subject<SeatUpdateMessage>();
  private reconnectAttempts = 0;
  private maxReconnectAttempts = 5;
  private reconnectDelay = 2000;
  private currentShowId: number | null = null;

  constructor() {}

  /**
   * Connect to WebSocket server
   */
  connect(): void {
    if (this.socket && this.socket.readyState === WebSocket.OPEN) {
      console.log('WebSocket already connected');
      return;
    }

    // WebSocket URL - note: no /api prefix for WebSocket
    const wsUrl = environment.apiUrl.replace('http://', 'ws://').replace('https://', 'wss://').replace('/api', '') + '/ws/seat-updates';
    console.log('Connecting to WebSocket:', wsUrl);

    try {
      this.socket = new WebSocket(wsUrl);

      this.socket.onopen = () => {
        console.log('✅ WebSocket connected successfully');
        this.reconnectAttempts = 0;
        
        // Re-subscribe to show if we were subscribed before
        if (this.currentShowId) {
          this.subscribeToShow(this.currentShowId);
        }
      };

      this.socket.onmessage = (event) => {
        try {
          const message: SeatUpdateMessage = JSON.parse(event.data);
          console.log('📨 WebSocket message received:', message);
          this.messageSubject.next(message);
        } catch (error) {
          console.error('Failed to parse WebSocket message:', error);
        }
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
      this.attemptReconnect();
    }
  }

  /**
   * Subscribe to seat updates for a specific show
   */
  subscribeToShow(showId: number): void {
    this.currentShowId = showId;
    
    if (!this.socket || this.socket.readyState !== WebSocket.OPEN) {
      console.log('WebSocket not connected, connecting first...');
      this.connect();
      // Will auto-subscribe when connection opens
      return;
    }

    const message = {
      type: 'subscribe',
      showId: showId
    };

    this.socket.send(JSON.stringify(message));
    console.log('📤 Subscribed to show:', showId);
  }

  /**
   * Unsubscribe from current show (but keep connection alive)
   */
  unsubscribe(): void {
    if (this.socket && this.socket.readyState === WebSocket.OPEN && this.currentShowId) {
      const message = {
        type: 'unsubscribe'
      };
      this.socket.send(JSON.stringify(message));
      console.log('Unsubscribed from show:', this.currentShowId);
      this.currentShowId = null;
    }
  }

  /**
   * Get observable for seat update messages
   */
  getMessages(): Observable<SeatUpdateMessage> {
    return this.messageSubject.asObservable();
  }

  /**
   * Disconnect from WebSocket
   */
  disconnect(): void {
    if (this.socket) {
      this.socket.close();
      this.socket = null;
      this.currentShowId = null;
      console.log('WebSocket disconnected manually');
    }
  }

  /**
   * Attempt to reconnect with exponential backoff
   */
  private attemptReconnect(): void {
    if (this.reconnectAttempts >= this.maxReconnectAttempts) {
      console.error('Max reconnect attempts reached');
      return;
    }

    this.reconnectAttempts++;
    const delay = this.reconnectDelay * Math.pow(2, this.reconnectAttempts - 1);
    
    console.log(`Attempting to reconnect in ${delay}ms (attempt ${this.reconnectAttempts}/${this.maxReconnectAttempts})`);
    
    setTimeout(() => {
      this.connect();
    }, delay);
  }

  /**
   * Check if WebSocket is connected
   */
  isConnected(): boolean {
    return this.socket !== null && this.socket.readyState === WebSocket.OPEN;
  }
}
