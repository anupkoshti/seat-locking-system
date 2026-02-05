#!/bin/bash

echo "🎬 Starting BookMyShow-style Seat Booking System"
echo "================================================"

# Check if Docker is running
if ! docker info > /dev/null 2>&1; then
    echo "❌ Docker is not running. Please start Docker first."
    exit 1
fi

# Start infrastructure services
echo "🚀 Starting infrastructure services (PostgreSQL, Kafka, Redis)..."
docker-compose up -d

# Wait for services to be ready
echo "⏳ Waiting for services to be ready..."
sleep 30

# Check if PostgreSQL is ready
echo "🔍 Checking PostgreSQL connection..."
until docker exec booking-postgres pg_isready -U booking_user -d booking_system; do
    echo "Waiting for PostgreSQL..."
    sleep 2
done

echo "✅ PostgreSQL is ready!"

# Check if Kafka is ready
echo "🔍 Checking Kafka connection..."
sleep 10
echo "✅ Kafka should be ready!"

# Build and run the Spring Boot application
echo "🏗️  Building Spring Boot application..."
./mvnw clean compile

echo "🚀 Starting Spring Boot application..."
echo "📊 Application will be available at: http://localhost:8080"
echo "🔌 WebSocket endpoint: ws://localhost:8080/ws"
echo ""
echo "📋 API Endpoints:"
echo "  GET    /api/movies                    - Get all movies"
echo "  GET    /api/shows                     - Get all shows"
echo "  GET    /api/seats/{showId}            - Get seat map"
echo "  POST   /api/seats/lock                - Lock a seat (THE CRITICAL ENDPOINT)"
echo "  DELETE /api/seats/lock                - Release a seat"
echo "  POST   /api/bookings                  - Create booking"
echo "  POST   /api/payments/process          - Process payment"
echo ""
echo "🎯 Test the seat locking mechanism:"
echo "curl -X POST http://localhost:8080/api/seats/lock \\"
echo "  -H 'Content-Type: application/json' \\"
echo "  -d '{\"showId\":1,\"seatId\":1,\"userId\":\"user123\"}'"
echo ""

./mvnw spring-boot:run