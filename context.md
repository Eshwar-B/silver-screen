# BookMyShow — Project Context

## Overview
A full-stack movie booking platform inspired by BookMyShow, built with Spring Boot (backend) and React (frontend), running in Docker containers.

## Stack
- **Backend**: Java 17, Spring Boot 3.3.5, Spring Security, JPA/Hibernate, Flyway
- **Frontend**: React 18, Vite, Redux Toolkit, React Router
- **Database**: MySQL 8.0
- **Cache**: Redis 7
- **Messaging**: Kafka + Zookeeper
- **Monitoring**: Prometheus + Grafana
- **Container Orchestration**: Docker Compose

## Architecture

### Data Flow
```
Frontend (port 3000) → Nginx proxy → Backend API (port 3001/8080)
                                     ↓
                              MySQL + Redis + Kafka
```

### Ports
| Service    | Host Port | Container Port |
|------------|-----------|---------------|
| Frontend   | 3000      | 80 (Nginx)    |
| Backend    | 3001      | 8080          |
| MySQL      | 3307      | 3306          |
| Redis      | 6379      | 6379          |
| Kafka      | 9092      | 9092          |
| Zookeeper  | 2181      | 2181          |
| Prometheus | 9090      | 9090          |
| Grafana    | 3002      | 3000          |

### Auth
- JWT-based authentication
- Public: GET `/movies/**`, `/theatres/**`, `/shows/**`, `/screens/**`, `/auth/**`, `/actuator/**`
- Protected: POST/PUT/DELETE + bookings, payments
- Admin: POST operations on movies/theatres/shows/screens
- Admin account: created on the first start from `ADMIN_EMAIL` and `ADMIN_PASSWORD` in `.env` (see `.env.example`)

## Database Schema (Flyway Migrations)

### Migration Order
1. **V1** — Schema: users, movies, theatres, screens, shows, seats, show_seat_inventory, bookings, booking_seats, payments
2. **V2** — Seed data: 10 movies, 5 theatres, 15 screens, seats, ~22 shows, inventory
3. **V3** — Add `poster_url` column + poster URLs for all 10 movies
4. **V4** — Refresh shows with dates 1000 days in future + regenerate inventory
5. **V5** — Add `rating`, `trailer_url`, `status` columns + realistic Hyderabad demo data (8 theatres, 24 screens, ~43 shows, inventory)

### Key Tables
| Table                | Purpose                                    |
|----------------------|--------------------------------------------|
| `movies`             | Movie catalog with posters, ratings, etc.  |
| `theatres`           | Theatre locations (Hyderabad)              |
| `screens`            | Screens per theatre, rows/seat config      |
| `seats`              | Individual seats per screen                |
| `shows`              | Movie screenings with times/prices         |
| `show_seat_inventory`| Per-show seat availability w/ locking      |
| `bookings`           | User bookings                              |
| `booking_seats`      | Seats within each booking                  |
| `payments`           | Payment transactions                       |
| `users`              | User accounts (ADMIN/USER roles)           |

### Enums
- `seatTypeEnum`: REGULAR, PREMIUM, RECLINER
- `seatInventoryStatusEnum`: AVAILABLE, LOCKED, BOOKED
- `showStatusEnum`: SCHEDULED, CANCELLED, COMPLETED
- `bookingStatusEnum`: INITIATED, CONFIRMED, CANCELLED, FAILED
- `paymentStatusEnum`: PENDING, SUCCESS, FAILED, REFUNDED
- `paymentMethodEnum`: UPI, CARD, WALLET, NET_BANKING
- `movieStatusEnum`: NOW_SHOWING, COMING_SOON
- `userRoleEnum`: USER, ADMIN

## API Endpoints

### Public (No Auth)
| Method | Endpoint                          | Description                |
|--------|-----------------------------------|----------------------------|
| POST   | `/auth/register`                  | Register new user          |
| POST   | `/auth/login`                     | Login, returns JWT         |
| GET    | `/movies`                         | List all active movies     |
| GET    | `/movies/{id}`                    | Movie details              |
| GET    | `/theatres?city={city}`           | Theatres by city           |
| GET    | `/theatres/{id}`                  | Theatre details            |
| GET    | `/shows?movieId={id}`             | Upcoming shows for movie   |
| GET    | `/shows/{id}`                     | Show details               |
| GET    | `/screens?theatreId={id}`         | Screens for theatre        |
| GET    | `/screens/{sid}/shows/{showId}/seats` | Seat map for show     |
| GET    | `/actuator/health`                | Health check               |

### Protected (JWT Required)
| Method | Endpoint                          | Description                |
|--------|-----------------------------------|----------------------------|
| POST   | `/bookings`                       | Initiate booking           |
| GET    | `/bookings`                       | My bookings                |
| GET    | `/bookings/{id}`                  | Booking details            |
| DELETE | `/bookings/{id}/cancel`           | Cancel booking             |
| POST   | `/payments`                       | Process payment            |
| GET    | `/payments/booking/{bookingId}`   | Payment by booking         |

### Admin (JWT + ADMIN role)
| Method | Endpoint                          | Description                |
|--------|-----------------------------------|----------------------------|
| POST   | `/movies`                         | Create movie               |
| POST   | `/theatres`                       | Create theatre             |
| POST   | `/screens`                        | Create screen + seats      |
| POST   | `/shows`                          | Schedule show              |

## Frontend Routes
| Path              | Component           | Auth Required |
|-------------------|---------------------|---------------|
| `/movies`         | MoviesPage          | No            |
| `/movies/:id`     | MovieDetailPage     | No            |
| `/shows`          | ShowsPage           | No            |
| `/shows/:showId/seats` | SeatSelectionPage | Yes        |
| `/booking/confirm`| BookingConfirmPage  | Yes           |
| `/my-bookings`    | MyBookingsPage      | Yes           |
| `/login`          | LoginPage           | No            |
| `/register`       | RegisterPage        | No            |
| `/admin`          | AdminPage           | ADMIN only    |

## Frontend State (Redux)
- **authSlice**: token, user, loading, error
- **movieSlice**: list, selected, loading, error
- **bookingSlice**: current, list, payment, selectedSeats, loading, error

## Known Issues & Fixes
1. ✅ **JWT filter throws on stale tokens** — Added try-catch around `loadUserByUsername()` in `jwtAuthenticationFilter.java`
2. ✅ **Flyway V5 SQL syntax** — Fixed `TIMESTAMP(@today, ...)` → `CONCAT(@today, ' ...')` and `@today + N` → `@today + INTERVAL N DAY`
3. ✅ **Hibernate enum type mismatch** — `releaseExpiredLocks()` params changed from `String` to `seatInventoryStatusEnum`
4. ✅ **Duplicate `const styles`** — Removed duplicate in `MyBookingsPage.jsx`
5. ✅ **@EnableScheduling conflict** — Moved from `SeatLockCleanupService` to `SchedulingConfig.java`
6. ✅ **Show dates in past** — All show dates use `CURDATE() + INTERVAL` to always be in the future
7. ✅ **@Cacheable stale results** — Removed `@Cacheable` from `getUpcomingByMovie()` to prevent caching empty results
8. ✅ **Missing movie poster images** — Frontend now shows elegant initials-on-gradient fallback for all broken/missing poster URLs (`utils/helpers.js`)
9. ✅ **Movie catalog expanded** — 6 new movies added (Interstellar, The Dark Knight, Mufasa, Stree 2, Vijay 69, Lucky Baskhar) for a total of 16 movies
10. ✅ **Full Hyderabad data** — 8 theatres, 24 screens, ~3,200+ seats, shows across 3 days with seat inventory
