# BookMyShow Frontend - Angular Application

A modern, aesthetic Angular frontend for the seat booking system with JWT authentication, real-time seat selection, and payment processing.

## 🎨 Features

### User Authentication
- **Login & Registration**: Beautiful, gradient-styled authentication pages
- **JWT Token Management**: Secure token-based authentication
- **Protected Routes**: Route guards for authenticated pages
- **User Profile**: View and manage user information

### Movie Browsing
- **Movie Catalog**: Grid layout with movie posters and details
- **Movie Details**: Genre, rating, duration, and description
- **Responsive Design**: Works seamlessly on desktop and mobile

### Seat Selection
- **Interactive Seat Map**: Visual seat layout with row and seat numbers
- **Real-time Availability**: Color-coded seats (Available, Selected, Booked, Locked)
- **Show Time Selection**: Choose from multiple show times
- **Seat Locking**: Temporary seat reservation during booking
- **Price Calculation**: Real-time total amount calculation

### Booking Management
- **Booking Confirmation**: Beautiful confirmation page with booking details
- **Payment Processing**: Simulated payment flow
- **My Bookings**: View all user bookings with status
- **Booking History**: Track confirmed, pending, and cancelled bookings

### UI/UX Features
- **Modern Design**: Gradient backgrounds and smooth animations
- **Responsive Layout**: Mobile-first design approach
- **Loading States**: Spinners and loading indicators
- **Error Handling**: User-friendly error messages
- **Smooth Transitions**: CSS animations and hover effects

## 🚀 Technology Stack

- **Framework**: Angular 19
- **Language**: TypeScript
- **Styling**: SCSS with custom variables
- **HTTP Client**: Angular HttpClient with interceptors
- **Routing**: Angular Router with lazy loading
- **State Management**: RxJS Observables and BehaviorSubjects
- **Build Tool**: Angular CLI

## 📁 Project Structure

```
booking-frontend/
├── src/
│   ├── app/
│   │   ├── components/
│   │   │   ├── login/              # Login page
│   │   │   ├── register/           # Registration page
│   │   │   ├── navbar/             # Navigation bar
│   │   │   ├── home/               # Landing page
│   │   │   ├── movies/             # Movie listing
│   │   │   ├── seat-selection/     # Seat selection interface
│   │   │   ├── booking-confirmation/ # Booking success page
│   │   │   └── my-bookings/        # User bookings list
│   │   ├── services/
│   │   │   ├── auth.service.ts     # Authentication service
│   │   │   ├── movie.service.ts    # Movie API service
│   │   │   └── booking.service.ts  # Booking API service
│   │   ├── models/
│   │   │   ├── user.model.ts       # User interfaces
│   │   │   └── movie.model.ts      # Movie/Booking interfaces
│   │   ├── interceptors/
│   │   │   └── auth.interceptor.ts # JWT token interceptor
│   │   ├── app.component.ts        # Root component
│   │   ├── app.routes.ts           # Route configuration
│   │   └── app.config.ts           # App configuration
│   ├── environments/
│   │   └── environment.ts          # Environment variables
│   ├── styles.scss                 # Global styles
│   └── index.html                  # HTML entry point
├── angular.json                    # Angular configuration
├── package.json                    # Dependencies
└── tsconfig.json                   # TypeScript configuration
```

## 🛠️ Installation & Setup

### Prerequisites
- Node.js (v18 or higher)
- npm (v9 or higher)
- Angular CLI (v19 or higher)

### Installation Steps

1. **Navigate to frontend directory**:
   ```bash
   cd booking-frontend
   ```

2. **Install dependencies**:
   ```bash
   npm install
   ```

3. **Configure API endpoint** (if needed):
   Edit `src/environments/environment.ts`:
   ```typescript
   export const environment = {
     production: false,
     apiUrl: 'http://localhost:8080/api'
   };
   ```

4. **Start development server**:
   ```bash
   npm start
   ```
   or
   ```bash
   ng serve
   ```

5. **Access the application**:
   Open browser and navigate to `http://localhost:4200`

## 🎯 Available Scripts

- `npm start` - Start development server
- `npm run build` - Build for production
- `npm run watch` - Build and watch for changes
- `npm test` - Run unit tests
- `ng serve --open` - Start server and open browser

## 🔐 Authentication Flow

1. **User Registration**:
   - Navigate to `/register`
   - Fill in user details
   - Submit form
   - Redirect to login page

2. **User Login**:
   - Navigate to `/login`
   - Enter username/email and password
   - JWT tokens stored in localStorage
   - Redirect to movies page

3. **Authenticated Requests**:
   - Auth interceptor adds JWT token to all API requests
   - Token automatically included in Authorization header

4. **Logout**:
   - Click logout button
   - Tokens cleared from localStorage
   - Redirect to login page

## 🎬 Booking Flow

1. **Browse Movies**:
   - View all available movies on `/movies`
   - Click on a movie to select

2. **Select Show**:
   - Choose show time from available slots
   - View show details and pricing

3. **Select Seats**:
   - Interactive seat map displays
   - Click seats to select/deselect
   - View real-time price calculation
   - Seats are color-coded by status

4. **Proceed to Payment**:
   - Review booking summary
   - Click "Proceed to Payment"
   - Seats are locked temporarily

5. **Confirm Booking**:
   - Payment is processed
   - Booking confirmation displayed
   - Booking reference generated

6. **View Bookings**:
   - Navigate to "My Bookings"
   - View all past and current bookings

## 🎨 Design System

### Color Palette
- **Primary Gradient**: `#667eea` to `#764ba2`
- **Success**: `#4caf50`
- **Warning**: `#ff9800`
- **Error**: `#f44336`
- **Text Primary**: `#333`
- **Text Secondary**: `#666`
- **Background**: `#f5f5f5`

### Typography
- **Font Family**: Segoe UI, Tahoma, Geneva, Verdana, sans-serif
- **Headings**: 700 weight
- **Body**: 400 weight
- **Buttons**: 600 weight

### Components
- **Border Radius**: 10px - 20px for cards
- **Box Shadow**: Layered shadows for depth
- **Transitions**: 0.3s ease for smooth interactions
- **Hover Effects**: Transform and shadow changes

## 📱 Responsive Design

- **Desktop**: Full layout with grid displays
- **Tablet**: Adjusted grid columns
- **Mobile**: Single column layout, stacked navigation

### Breakpoints
- Mobile: < 768px
- Tablet: 768px - 1024px
- Desktop: > 1024px

## 🔧 Configuration

### API Endpoints
All API endpoints are configured in `environment.ts`:
- Base URL: `http://localhost:8080/api`
- Auth endpoints: `/auth/*`
- Movie endpoints: `/movies/*`
- Booking endpoints: `/bookings/*`, `/seats/*`, `/payments/*`

### HTTP Interceptor
The auth interceptor automatically:
- Adds JWT token to requests
- Handles authentication errors
- Manages token refresh (if implemented)

## 🚦 Routing

| Route | Component | Description | Auth Required |
|-------|-----------|-------------|---------------|
| `/` | Home | Landing page | No |
| `/login` | Login | User login | No |
| `/register` | Register | User registration | No |
| `/movies` | Movies | Movie listing | No |
| `/seat-selection/:movieId` | SeatSelection | Seat booking | Yes |
| `/booking-confirmation/:bookingId` | BookingConfirmation | Booking success | Yes |
| `/my-bookings` | MyBookings | User bookings | Yes |

## 🎭 Component Details

### Login Component
- Form validation
- Error handling
- Loading states
- Redirect after login

### Register Component
- Multi-field form
- Password confirmation
- Email validation
- Success message

### Movies Component
- Grid layout
- Movie cards with hover effects
- Poster images
- Genre, rating, duration display

### Seat Selection Component
- Interactive seat map
- Row and seat number display
- Color-coded seat status
- Show time selection
- Price calculation
- Booking summary

### Booking Confirmation Component
- Success animation
- Booking details display
- Payment status
- Action buttons

### My Bookings Component
- Booking cards
- Status badges
- Booking details
- Date formatting

## 🔒 Security Features

- JWT token authentication
- HTTP-only token storage
- Secure API communication
- Protected routes
- Auto-logout on token expiry

## 🎨 Styling Guidelines

### SCSS Structure
- Component-specific styles in component `.scss` files
- Global styles in `styles.scss`
- Variables for colors and spacing
- Mixins for reusable styles

### CSS Best Practices
- BEM naming convention
- Mobile-first approach
- Flexbox and Grid layouts
- CSS animations for smooth UX

## 📦 Build & Deployment

### Development Build
```bash
ng build
```

### Production Build
```bash
ng build --configuration production
```

### Build Output
- Output directory: `dist/booking-frontend`
- Optimized and minified files
- Ready for deployment

### Deployment Options
- **Static Hosting**: Netlify, Vercel, GitHub Pages
- **Server**: Nginx, Apache
- **Cloud**: AWS S3, Google Cloud Storage, Azure

## 🐛 Troubleshooting

### Common Issues

1. **API Connection Error**:
   - Check backend is running on port 8080
   - Verify API URL in environment.ts
   - Check CORS configuration

2. **Authentication Issues**:
   - Clear localStorage
   - Check JWT token format
   - Verify backend authentication

3. **Build Errors**:
   - Delete `node_modules` and reinstall
   - Clear Angular cache: `ng cache clean`
   - Check TypeScript version compatibility

## 🚀 Future Enhancements

- [ ] WebSocket integration for real-time seat updates
- [ ] Payment gateway integration
- [ ] Movie search and filters
- [ ] User reviews and ratings
- [ ] Booking cancellation
- [ ] Email notifications
- [ ] QR code for tickets
- [ ] Theater location maps
- [ ] Multi-language support
- [ ] Dark mode theme

## 📄 License

This project is part of the BookMyShow seat booking system.

## 👥 Support

For issues and questions:
- Check the backend API documentation
- Review Angular documentation
- Check browser console for errors
