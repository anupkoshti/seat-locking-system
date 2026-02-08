#!/bin/bash

# Script to push project to GitHub with feature-wise commits
# Run this script: bash push-to-github.sh

set -e  # Exit on error

echo "🚀 Starting Git push with feature-wise commits..."

# 1. Add .gitignore
echo "📝 Commit 1: .gitignore"
git add .gitignore
git commit -m "chore: add .gitignore file"

# 2. Initial project setup
echo "📝 Commit 2: Initial project setup"
git add pom.xml mvnw mvnw.cmd .mvn/ docker-compose.yml init.sql start.sh
git commit -m "feat: initial project setup with Spring Boot, Docker Compose, and PostgreSQL"

# 3. Backend entities and database
echo "📝 Commit 3: Database entities"
git add src/main/java/com/bookingapp/entity/ src/main/resources/
git commit -m "feat: add database entities (User, Movie, Show, Seat, Booking)"

# 4. Security and authentication
echo "📝 Commit 4: Authentication"
git add src/main/java/com/bookingapp/security/ src/main/java/com/bookingapp/dto/auth/ src/main/java/com/bookingapp/config/SecurityConfig.java
git commit -m "feat: implement JWT authentication and authorization"

# 5. Repositories
echo "📝 Commit 5: Repositories"
git add src/main/java/com/bookingapp/repository/
git commit -m "feat: add JPA repositories with pessimistic locking"

# 6. Seat locking service (core feature)
echo "📝 Commit 6: Seat locking mechanism"
git add src/main/java/com/bookingapp/service/SeatLockingService.java src/main/java/com/bookingapp/dto/SeatLock*
git commit -m "feat: implement seat locking mechanism with 10-minute expiry"

# 7. Kafka event streaming
echo "📝 Commit 7: Kafka integration"
git add src/main/java/com/bookingapp/config/KafkaConfig.java src/main/java/com/bookingapp/events/ src/main/java/com/bookingapp/service/EventConsumerService.java
git commit -m "feat: add Kafka event streaming for audit trail"

# 8. Redis Pub/Sub for real-time updates
echo "📝 Commit 8: Redis Pub/Sub"
git add src/main/java/com/bookingapp/service/RedisPubSubService.java src/main/java/com/bookingapp/config/RedisConfig.java
git commit -m "feat: implement Redis Pub/Sub for real-time messaging"

# 9. WebSocket for live updates
echo "📝 Commit 9: WebSocket"
git add src/main/java/com/bookingapp/websocket/ src/main/java/com/bookingapp/config/WebSocketConfig.java
git commit -m "feat: add WebSocket support for real-time seat updates"

# 10. REST controllers
echo "📝 Commit 10: REST controllers"
git add src/main/java/com/bookingapp/controller/
git commit -m "feat: add REST API controllers"

# 11. Services
echo "📝 Commit 11: Business services"
git add src/main/java/com/bookingapp/service/AuthService.java src/main/java/com/bookingapp/service/BookingService.java src/main/java/com/bookingapp/service/PaymentService.java src/main/java/com/bookingapp/service/SeatService.java src/main/java/com/bookingapp/service/ShowService.java src/main/java/com/bookingapp/service/NotificationService.java
git commit -m "feat: implement business logic services"

# 12. DTOs
echo "📝 Commit 12: DTOs"
git add src/main/java/com/bookingapp/dto/
git commit -m "feat: add Data Transfer Objects (DTOs)"

# 13. Frontend setup
echo "📝 Commit 13: Frontend setup"
git add booking-frontend/package.json booking-frontend/package-lock.json booking-frontend/angular.json booking-frontend/tsconfig*.json booking-frontend/.editorconfig booking-frontend/.gitignore booking-frontend/README.md booking-frontend/FRONTEND_README.md booking-frontend/start-frontend.sh
git commit -m "feat: setup Angular frontend project"

# 14. Frontend core files
echo "📝 Commit 14: Frontend core"
git add booking-frontend/src/index.html booking-frontend/src/main.ts booking-frontend/src/main.server.ts booking-frontend/src/server.ts booking-frontend/src/styles.scss booking-frontend/public/
git commit -m "feat: add frontend core files and assets"

# 15. Frontend app structure
echo "📝 Commit 15: Frontend app structure"
git add booking-frontend/src/app/app.component.* booking-frontend/src/app/app.config.* booking-frontend/src/app/app.routes.ts
git commit -m "feat: configure Angular app structure and routing"

# 16. Frontend services
echo "📝 Commit 16: Frontend services"
git add booking-frontend/src/app/services/ booking-frontend/src/app/interceptors/
git commit -m "feat: add frontend services (auth, booking, movie, websocket)"

# 17. Frontend models
echo "📝 Commit 17: Frontend models"
git add booking-frontend/src/app/models/
git commit -m "feat: add frontend TypeScript models"

# 18. Frontend components
echo "📝 Commit 18: Frontend components"
git add booking-frontend/src/app/components/
git commit -m "feat: add Angular components (login, register, movies, seat-selection, payment)"

# 19. Frontend environments
echo "📝 Commit 19: Frontend environments"
git add booking-frontend/src/environments/
git commit -m "feat: add frontend environment configuration"

# 20. Documentation
echo "📝 Commit 20: Documentation"
git add *.md
git commit -m "docs: add comprehensive documentation and guides"

# 21. Add remote and push
echo "🔗 Adding remote repository..."
git remote add origin https://github.com/anupkoshti/seat-locking-system.git 2>/dev/null || echo "Remote already exists"

echo "🌿 Setting main branch..."
git branch -M main

echo "⬆️  Pushing to GitHub..."
git push -u origin main --force

echo "✅ Successfully pushed to GitHub!"
echo "🎉 Repository: https://github.com/anupkoshti/seat-locking-system"
