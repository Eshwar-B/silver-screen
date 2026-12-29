# 🎬 Silver Screen: a movie ticket booking demo

A student project inspired by BookMyShow, and not connected to that company. Payments are simulated and no real tickets are sold.

A complete ticket booking system built with Java 17, Spring Boot 3, React, MySQL, MongoDB, Kafka, Redis, and Docker.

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
| Backend API   | http://localhost:3001            | JWT protected        |
| Grafana       | http://localhost:3002            | admin / `GRAFANA_PASSWORD` in `.env` |
| Prometheus    | http://localhost:9090            | none, open on this PC only |
| MySQL         | localhost:3307, open on this PC only | root / `MYSQL_ROOT_PASSWORD` in `.env` |
| Redis, Kafka  | not open outside Docker          | Redis: `REDIS_PASSWORD` in `.env` |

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
│       ├── mongo/               ← Movie details, search and booking history (MongoDB)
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
GET  /movies?search=… → search by title, actor or director
GET  /movies/{id}     → get movie by ID, with cast and directors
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
GET    /bookings/{id}/history → when it was booked, paid and cancelled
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

## 🍃 MongoDB (optional)

Set `MONGODB_URI` to turn it on. MySQL still decides everything about seats and money.

- `movie_details`: directors, cast and music of each movie. The app fills it from `movie-details.json` after it starts.
- `booking_history`: when each booking was made, paid and cancelled.
- On MongoDB Atlas, search also forgives small spelling mistakes. Other MongoDB servers find exact spellings only.
- When MongoDB is off or down, browsing, title search, booking and payment still work.

---

## ☁️ Free Hosting (Vercel + Render)

The website runs on Vercel, the backend on Render, and the database on TiDB Cloud, which speaks MySQL.

| Where | What to set |
|---|---|
| TiDB Cloud | Run `hosting/copy-to-tidb.ps1` once. It copies the demo movies, theatres and shows, but no users or bookings. |
| MongoDB Atlas | Optional. Create a free cluster and a database user, and allow the addresses listed in Render under Connect > Outbound. |
| Render | New > Blueprint > this repository. It reads `render.yaml` and asks for the private values. |
| Vercel | Root directory `frontend`, and `VITE_API_URL` = the Render address, without a `/` at the end. |

- Kafka and Redis are off there (`KAFKA_ENABLED=false`, `REDIS_ENABLED=false`). Events are then handled inside the app and nothing is cached.
- Render's free plan stops the backend after 15 quiet minutes. The website shows a notice and waits while it starts again.
- An empty TiDB database cannot run the older migrations, because they use stored procedures. Copy the data first.
- `DEMO_SHOWS=true` plans demo shows again when they are over, so there is always something to book.
- Only `/actuator/health` is public. Docker also opens the metrics for Prometheus, on this computer only.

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
- **Alerts**: http://localhost:9090/alerts, set in `monitoring/prometheus/alerts.yml`
- **Grafana**: http://localhost:3002, with the data source and a dashboard already set up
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
curl http://localhost:3001/actuator/health
```
