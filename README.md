# 🎬 BookMyShow — Production-Grade Spring Boot Monolith

A complete ticket booking system built with Java 17, Spring Boot 3, React, Kafka, Redis, and Docker.

---

## 🚀 ONE COMMAND TO RUN EVERYTHING

First time only: copy `.env.example` to `.env` and fill it in. The comments in the file say how to create each value. Git ignores `.env`, and nothing starts without it.

```bash
docker compose up --build
```

All services start automatically in the correct order.

---

## 📦 What Starts

| Service       | URL                              | Credentials          |
|---------------|----------------------------------|----------------------|
| Frontend (React) | http://localhost:3000         | Register to use      |
| Backend API   | http://localhost:8080            | JWT protected        |
| Grafana       | http://localhost:3001            | admin / admin123     |
| Prometheus    | http://localhost:9090            | —                    |
| MySQL         | localhost:3307                   | root / `MYSQL_ROOT_PASSWORD` in `.env` |
| Redis         | localhost:6379                   | —                    |
| Kafka         | localhost:9092                   | —                    |

---

## 🏗️ Architecture

```
bookmyshow/
├── backend/                     ← Spring Boot 3 (Java 17)
│   └── src/main/java/com/bookmyshow/
│       ├── controller/          ← REST API layer
│       ├── service/             ← Business logic
│       ├── repository/          ← Spring Data JPA
│       ├── entity/              ← JPA entities
│       ├── dto/                 ← Request/Response DTOs
│       ├── security/            ← JWT auth + Spring Security
│       ├── kafka/               ← Event producers & consumers
│       ├── cache/               ← Redis configuration
│       ├── designpattern/       ← Strategy, Factory, Builder
│       ├── exception/           ← Global error handling
│       └── config/              ← App configuration
├── frontend/                    ← React + Redux Toolkit
│   └── src/
│       ├── pages/               ← All page components
│       ├── components/          ← Reusable UI components
│       ├── store/slices/        ← Redux state
│       └── services/api.js      ← Axios with JWT interceptor
├── monitoring/
│   └── prometheus/prometheus.yml
└── docker-compose.yml           ← One-command startup
```

---

## 🎟️ Full Booking Flow

1. **Register/Login** → JWT issued
2. **Browse movies** → Redis cached (30 min TTL)
3. **Pick a show** → Shows cached per movie (5 min TTL)
4. **Select seats** → Seat map loaded per show/screen
5. **Initiate booking** → Seats LOCKED with 10-min expiry (Optimistic Locking via `@Version`)
6. **Choose payment** → UPI / Card / Wallet / NetBanking (Strategy Pattern)
7. **Payment processed** → Circuit Breaker (Resilience4j) protects gateway
8. **Booking CONFIRMED** → Seats marked BOOKED
9. **Kafka events fired** → `booking-created`, `payment-completed`
10. **Consumers react** → Notification + Audit consumers log independently (Observer Pattern)

---

## 🧠 Design Patterns Used

| Pattern    | Where                                                    |
|------------|----------------------------------------------------------|
| Strategy   | `PaymentStrategy` — UPI/Card/Wallet/NetBanking           |
| Factory    | `PaymentStrategyFactory` — picks strategy by method enum |
| Builder    | `BookingBuilder` — constructs valid booking aggregate     |
| Singleton  | Kafka config via Spring `@Bean` (IoC-managed)            |
| Observer   | Kafka producers/consumers — decoupled event reactions    |

---

## 🔐 Authentication

```bash
# Register
POST http://localhost:8080/auth/register
{ "name": "Raj", "email": "raj@example.com", "password": "secret123" }

# Login
POST http://localhost:8080/auth/login
{ "email": "raj@example.com", "password": "secret123" }
# → returns { "token": "eyJ..." }

# Use token
Authorization: Bearer eyJ...
```

---

## 📡 API Reference

### Movies (public GET, ADMIN POST)
```
GET  /movies          → list all active movies (Redis cached)
GET  /movies/{id}     → get movie by ID
POST /movies          → create movie [ADMIN]
```

### Theatres & Shows
```
GET  /theatres?city=Hyderabad  → theatres by city (Redis cached)
GET  /shows?movieId=1          → upcoming shows for movie
POST /shows                    → create show [ADMIN]
```

### Screens & Seats [ADMIN]
```
POST /screens                             → create screen (auto-generates seats)
GET  /screens?theatreId=1                 → screens for theatre
GET  /screens/{screenId}/shows/{showId}/seats → seat availability map
```

### Booking & Payment [USER]
```
POST   /bookings              → initiate booking (locks seats)
GET    /bookings              → my bookings
GET    /bookings/{id}         → booking details
DELETE /bookings/{id}/cancel  → cancel booking (releases seats)
POST   /payments              → process payment
GET    /payments/booking/{id} → payment details
```

---

## 🛠️ Admin Setup Flow (via Admin Dashboard at /admin)

1. Create a Movie
2. Create a Theatre
3. Create a Screen → seats auto-generated
4. Schedule a Show
5. Users can now book!

Or use the Admin page in the UI (log in with the `ADMIN_EMAIL` and `ADMIN_PASSWORD` you set in `.env`; copy `.env.example` to start).

---

## ⚙️ Concurrency Handling

`showSeatInventoryEntity` has `@Version` (optimistic locking):
- Two users select the same seat simultaneously
- First commit succeeds, second gets `ObjectOptimisticLockingFailureException`
- `@Retryable` in `bookingService` retries up to 3 times with 200ms backoff
- Much better than pessimistic locking: zero DB lock overhead under normal load

---

## 📊 Monitoring

- **Prometheus**: http://localhost:9090 — scrapes `/actuator/prometheus` every 10s
- **Grafana**: http://localhost:3001 — add Prometheus datasource → `http://prometheus:9090`
  - Import dashboard ID `12900` for JVM metrics
  - Import dashboard ID `4701` for Spring Boot stats

---

## 🐛 Troubleshooting

```bash
# View all logs
docker compose logs -f

# View only backend logs
docker compose logs -f backend

# Restart just the backend (after code changes)
docker compose up --build backend

# Reset everything (clean DB). Also needed after changing MYSQL_ROOT_PASSWORD,
# because MySQL only reads it when it creates the database.
docker compose down -v && docker compose up --build

# Check backend health
curl http://localhost:8080/actuator/health
```

---

## 🔧 Copy to Your Repo

```bash
# Copy all generated files to your repo root
cp -r backend/src  /path/to/your/repo/src
cp -r frontend     /path/to/your/repo/frontend
cp docker-compose.yml monitoring pom.xml /path/to/your/repo/

# Commit and push
git add .
git commit -m "feat: complete BookMyShow implementation"
git push
```
