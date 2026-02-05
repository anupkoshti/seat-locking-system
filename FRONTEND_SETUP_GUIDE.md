# 🎬 BookMyShow Frontend Setup Guide

## Overview

A modern, aesthetic Angular frontend application for the seat booking system featuring:
- ✅ JWT Authentication (Login/Register)
- ✅ Movie Browsing with Beautiful UI
- ✅ Interactive Seat Selection
- ✅ Real-time Booking System
- ✅ Payment Processing
- ✅ Booking Management
- ✅ Responsive Design

## 🎨 UI Features

### Design Highlights
- **Modern Gradient Backgrounds**: Purple to pink gradients (#667eea to #764ba2)
- **Smooth Animations**: Slide-up effects, hover transitions
- **Card-based Layout**: Elevated cards with shadows
- **Interactive Elements**: Hover effects, color changes
- **Responsive Design**: Mobile-first approach

### Pages Created
1. **Login Page** - Gradient background with centered card
2. **Register Page** - Multi-field form with validation
3. **Movies Page** - Grid layout with movie cards
4. **Seat Selection** - Interactive seat map with theater layout
5. **Booking Confirmation** - Success page with booking details
6. **My Bookings** - List of user bookings with status badges
7. **Navbar** - Sticky navigation with user menu

## 🚀 Quick Start

### Option 1: Using the Start Script

```bash
cd booking-frontend
./start-frontend.sh
```

### Option 2: Manual Start

```bash
cd booking-frontend
npm install
npm start
```

The application will be available at: **http://localhost:4200**

## 📋 Prerequisites

Before starting the frontend, ensure:

1. **Backend is Running**:
   ```bash
   # In the root directory
   ./mvnw spring-boot:run
   ```
   Backend should be running on: http://localhost:8080

2. **Database is Running**:
   ```bash
   docker-compose up
   ```

3. **Node.js & npm Installed**:
   - Node.js v18+ 
   - npm v9+
   - Angular CLI v19+

## 🔗 API Integration

The frontend connects to the backend API at `http://localhost:8080/api`

### Endpoints Used:
- **Auth**: `/api/auth/login`, `/api/auth/register`, `/api/auth/profile`
- **Movies**: `/api/movies`, `/api/movies/{id}`, `/api/movies/{id}/shows`
- **Seats**: `/api/seats/show/{showId}`, `/api/seats/lock`, `/api/seats/unlock`
- **Bookings**: `/api/bookings`, `/api/bookings/user`, `/api/bookings/{id}`
- **Payments**: `/api/payments/process`

## 🎯 User Flow

### 1. Registration & Login
```
Register → Login → JWT Token Stored → Redirect to Movies
```

### 2. Booking Flow
```
Browse Movies → Select Movie → Choose Show Time → 
Select Seats → Lock Seats → Create Booking → 
Process Payment → Confirmation
```

### 3. View Bookings
```
My Bookings → View All Bookings → Booking Details
```

## 🎨 Component Structure

```
app/
├── components/
│   ├── login/                 # Authentication
│   ├── register/              # User registration
│   ├── navbar/                # Navigation
│   ├── home/                  # Landing page
│   ├── movies/                # Movie listing
│   ├── seat-selection/        # Seat booking
│   ├── booking-confirmation/  # Success page
│   └── my-bookings/           # Booking history
├── services/
│   ├── auth.service.ts        # Authentication logic
│   ├── movie.service.ts       # Movie API calls
│   └── booking.service.ts     # Booking API calls
├── models/
│   ├── user.model.ts          # User types
│   └── movie.model.ts         # Movie/Booking types
└── interceptors/
    └── auth.interceptor.ts    # JWT token injection
```

## 🔐 Authentication

### Login Credentials (Test Users)
```
Username: john_doe
Password: password123

Username: admin_user
Password: password123
```

### JWT Token Flow
1. User logs in → Backend returns JWT tokens
2. Tokens stored in localStorage
3. Auth interceptor adds token to all requests
4. Protected routes check for valid token

## 🎭 Features Showcase

### 1. Login Page
- Gradient purple background
- Centered white card with shadow
- Form validation
- Error messages
- Loading states

### 2. Movies Page
- Grid layout (responsive)
- Movie cards with posters
- Hover effects (lift and overlay)
- Genre, rating, duration badges
- "Book Now" button on hover

### 3. Seat Selection
- Theater screen indicator
- Row labels (A, B, C...)
- Seat numbers
- Color coding:
  - Gray: Available
  - Purple gradient: Selected
  - Red: Booked
  - Orange: Locked
- Real-time price calculation
- Fixed bottom booking summary

### 4. Booking Confirmation
- Success icon animation
- Booking reference number
- Payment status
- Action buttons
- Gradient background

### 5. My Bookings
- Card-based layout
- Status badges (Confirmed, Pending, Cancelled)
- Booking details with icons
- Hover effects

## 🎨 Styling Details

### Color Scheme
```scss
Primary Gradient: linear-gradient(135deg, #667eea 0%, #764ba2 100%)
Success: #4caf50
Warning: #ff9800
Error: #f44336
Background: #f5f5f5
Text: #333
Secondary Text: #666
```

### Typography
```scss
Font Family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif
Headings: 700 weight
Body: 400 weight
Buttons: 600 weight
```

### Animations
```scss
Slide Up: 0.5s ease-out
Hover Transform: translateY(-2px to -10px)
Transitions: 0.3s ease
Spinner: 1s linear infinite rotation
```

## 📱 Responsive Breakpoints

```scss
Mobile: < 768px
  - Single column layouts
  - Stacked navigation
  - Full-width buttons

Tablet: 768px - 1024px
  - 2-column grids
  - Adjusted spacing

Desktop: > 1024px
  - Multi-column grids
  - Full navigation
  - Optimal spacing
```

## 🔧 Configuration

### Environment Variables
Edit `src/environments/environment.ts`:
```typescript
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080/api'
};
```

### Proxy Configuration (Optional)
Create `proxy.conf.json` to avoid CORS:
```json
{
  "/api": {
    "target": "http://localhost:8080",
    "secure": false,
    "changeOrigin": true
  }
}
```

Then start with:
```bash
ng serve --proxy-config proxy.conf.json
```

## 🐛 Troubleshooting

### Issue: Cannot connect to backend
**Solution**: 
- Ensure backend is running on port 8080
- Check `environment.ts` has correct API URL
- Verify CORS is enabled in backend

### Issue: Login fails with 401
**Solution**:
- Check database has correct password hashes
- Verify user exists in database
- Check backend logs for authentication errors

### Issue: Seats not loading
**Solution**:
- Ensure show has seats initialized
- Check backend seat-bookings table
- Verify show ID is correct

### Issue: Build errors
**Solution**:
```bash
rm -rf node_modules package-lock.json
npm install
ng cache clean
npm start
```

## 📦 Build for Production

```bash
# Build
ng build --configuration production

# Output will be in dist/booking-frontend/browser/
# Deploy these files to your web server
```

## 🚀 Deployment Options

### 1. Netlify
```bash
ng build --configuration production
# Drag and drop dist/booking-frontend/browser/ to Netlify
```

### 2. Vercel
```bash
vercel --prod
```

### 3. GitHub Pages
```bash
ng build --configuration production --base-href /repo-name/
npx angular-cli-ghpages --dir=dist/booking-frontend/browser
```

### 4. Docker
```dockerfile
FROM node:18-alpine as build
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .
RUN npm run build

FROM nginx:alpine
COPY --from=build /app/dist/booking-frontend/browser /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
```

## 📊 Project Statistics

- **Components**: 8 standalone components
- **Services**: 3 services (Auth, Movie, Booking)
- **Models**: 2 model files with 15+ interfaces
- **Routes**: 7 routes configured
- **Styling**: SCSS with component-specific styles
- **Total Files**: 50+ files created

## ✨ Key Features Implemented

### Authentication
- [x] User registration with validation
- [x] User login with JWT
- [x] Token storage and management
- [x] Auth interceptor for API calls
- [x] Protected routes
- [x] Logout functionality

### Movie Browsing
- [x] Movie listing with grid layout
- [x] Movie details display
- [x] Show time selection
- [x] Responsive design

### Seat Booking
- [x] Interactive seat map
- [x] Real-time seat availability
- [x] Seat selection/deselection
- [x] Color-coded seat status
- [x] Price calculation
- [x] Seat locking mechanism

### Booking Management
- [x] Booking creation
- [x] Payment processing
- [x] Booking confirmation
- [x] Booking history
- [x] Status tracking

### UI/UX
- [x] Modern gradient design
- [x] Smooth animations
- [x] Loading states
- [x] Error handling
- [x] Responsive layout
- [x] Hover effects

## 🎓 Learning Resources

- [Angular Documentation](https://angular.io/docs)
- [Angular Material](https://material.angular.io/)
- [RxJS Documentation](https://rxjs.dev/)
- [TypeScript Handbook](https://www.typescriptlang.org/docs/)

## 📝 Next Steps

1. **Start the Backend**:
   ```bash
   ./mvnw spring-boot:run
   ```

2. **Start the Frontend**:
   ```bash
   cd booking-frontend
   npm start
   ```

3. **Access the Application**:
   - Frontend: http://localhost:4200
   - Backend API: http://localhost:8080/api

4. **Test the Flow**:
   - Register a new user
   - Login with credentials
   - Browse movies
   - Select seats and book
   - View your bookings

## 🎉 Success!

Your BookMyShow frontend is now ready! The application features:
- Beautiful, modern UI with gradient designs
- Smooth animations and transitions
- Fully functional booking system
- Responsive design for all devices
- Integration with Spring Boot backend

Enjoy booking movies! 🎬🍿
