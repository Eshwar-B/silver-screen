# 🎬 Silver Screen: a movie ticket booking demo

A student project inspired by BookMyShow, and not connected to that company. Payments are simulated and no real tickets are sold.

**Live site:** https://silver-screen-delta.vercel.app (free hosting: after a quiet time, the first visit can wait a few minutes until the server has started)

| | |
|---|---|
| ![Start page with search, filters and posters](docs/home.jpg) | ![Movie page with cast and showtimes](docs/movie.jpg) |
| ![Seat map with two chosen seats](docs/seats.jpg) | ![Ticket with a QR code](docs/ticket.jpg) |

**Built with** Java 17, Spring Boot 4, React 18, MySQL, MongoDB, Redis, Kafka and Docker.

**What it does**

- Search by title, actor or director, filter by language, genre and rating, and pick a day, city and theatre
- A seat map that refreshes itself, a 10-minute hold with a countdown, simulated payment by UPI, card, wallet or net banking, and a PDF ticket with a QR code
- Cancelling with a refund until 2 hours before the show, and the history of every booking
- Profile page: change the name or password, or sign out on all devices
- Admin page: add, change and remove movies, theatres, screens and shows, cancel a show with refunds for everyone, and see the sales

---

## 🏗️ Architecture

```mermaid
flowchart LR
    Browser["React website<br/>(Vercel, or Nginx in Docker)"] -->|JSON + JWT| API["Spring Boot API<br/>(Render, or Docker)"]
    API -->|movies, seats, bookings, payments| SQL[(MySQL or TiDB)]
    API -->|cast, search, booking history| Mongo[(MongoDB, optional)]
    API -->|theatres of a city| Redis[(Redis, optional)]
    SQL -->|saved events| Outbox[Outbox sender]
    Outbox --> Kafka{{Kafka, optional}}
    Kafka --> Notify[Notifications]
    Kafka --> Audit[Audit log and history]
    Kafka -->|failed 3 times| DLT[Dead-letter topics]
    Prometheus --> API
    Grafana --> Prometheus
```

MySQL alone decides about seats and money. Without MongoDB, Redis or Kafka the site still books and sells; without Kafka the events are handled inside the app.

```
backend/      Spring Boot: controller, service, repository, entity, dto, security, kafka, mongo, cache
              src/main/resources/db/migration: the database, step by step (Flyway)
frontend/     React: pages, components, store (Redux Toolkit), services/api.js, utils
              src/test: website tests    e2e: one test of the whole site in a real browser
hosting/      Demo data for TiDB Cloud, and the backup script
load-test/    Measures the backend with 100 users at once
monitoring/   Prometheus alerts and the Grafana dashboard
```

---

## 🚀 Run it with Docker

First time only: copy `.env.example` to `.env` and fill it in. The comments in the file say how to create each value. Git ignores `.env`, and nothing starts without it.

```bash
docker compose up --build
```

| Service | Address | Sign in |
|---|---|---|
| Website | http://localhost:3000 | create an account, or use `ADMIN_EMAIL` and `ADMIN_PASSWORD` from `.env` |
| API and its documentation | http://localhost:3001/swagger-ui.html | token from `POST /auth/login` |
| Grafana | http://localhost:3002 | admin / `GRAFANA_PASSWORD` |
| Prometheus and alerts | http://localhost:9090 | none, open on this computer only |
| MySQL | localhost:3307, open on this computer only | root / `MYSQL_ROOT_PASSWORD` |
| Redis, Kafka | not open outside Docker | |

---

## ✅ Tests

| What | How | Needs |
|---|---|---|
| 131 backend tests | `cd backend` and `mvnw.cmd package` (`./mvnw package` on Mac and Linux) | Java 17 or newer |
| 29 website tests | `cd frontend`, `npm ci` and `npm test` | Node 22 (20.19 also works) |
| The whole site in Chrome: sign up, hold a seat, pay, download the ticket, cancel | `npm run test:browser` | the running site |

The tests start their own databases, and for one test their own Kafka. [GitHub Actions](.github/workflows/tests.yml) runs all three on every push. It also builds and starts the whole Docker setup from above, books a ticket through it and checks that the booking's events went through Kafka.

### Load test

`node load-test/run.mjs http://localhost:3001` measured this on 29 December 2026:

| 100 users at once | Result |
|---|---|
| Browse for 10 seconds without pauses | 690 requests per second, 95% under 0.19 s (movies, shows) and 0.23 s (seat map), no errors |
| Book the same seat | 1 got it, 99 were told it is taken |
| Each book and pay for another seat | 100 of 100 worked, all within 0.9 s |

Backend, database and test ran on one laptop (Ryzen 5 5600H), without Redis and Kafka, and with the backend limited to 208 MB of Java memory as on Render. Render's free server is much slower, and was not measured.

---

## 🎟️ How a booking works

1. **Hold.** `POST /bookings` holds the seats for 10 minutes. Each seat of a show is a row with a version number (`@Version`). When two people take a seat at the same moment, the database accepts the first change only; the second is tried again, finds the seat taken, and gets a 409.
2. **Pay.** `POST /payments` asks the payment provider (simulated) through a circuit breaker. A failed payment is saved and never repeated by itself, so nobody pays twice. If the seats were lost in the meantime, the money goes back.
3. **Tell others.** The event is saved in the same transaction as the booking (outbox) and sent to Kafka afterwards, so no event is lost while Kafka is down. A message that fails three times is put aside in a `.DLT` topic.
4. **Clean up.** Every minute, holds that ran out are released and their bookings closed.

| Design pattern | Where |
|---|---|
| Strategy | `PaymentStrategy`: UPI, card, wallet, net banking |
| Factory | `PaymentStrategyFactory` picks the strategy |
| Builder | `BookingBuilder` creates a valid booking |
| Observer | Kafka producers and consumers |

---

## 📡 API

The full description, with a button to try every request, is at `/swagger-ui.html` on the backend. `API_DOCS=false` turns it off.

| Who | Requests |
|---|---|
| Everyone | `GET /movies` (`?search=`, `?language=`, `?genre=`, `?minRating=`), `/movies/{id}`, `/theatres`, `/shows`, `/screens/{id}/shows/{showId}/seats`; `POST /auth/register`, `/auth/login`, `/auth/forgot-password`, `/auth/reset-password`, `/auth/confirm-email` |
| Signed in | `POST /bookings`, `GET /bookings`, `/bookings/{id}`, `/bookings/{id}/history`, `DELETE /bookings/{id}/cancel`, `POST /payments`, `GET` and `PUT /users/me`, `PUT /users/me/password`, `POST /users/me/sign-out-everywhere`, `/users/me/confirm-email` |
| Admin | `POST`, `PUT` and `DELETE` for movies, theatres, screens and shows; `GET /admin/sales?from=&to=` |

Send the token as `Authorization: Bearer ...`. Five wrong passwords for an account mean a wait of 15 minutes.

---

## 🍃 MongoDB (optional)

Set `MONGODB_URI` to turn it on. MySQL still decides everything about seats and money.

- `movie_details`: directors, cast and music of each movie. The app fills it from `movie-details.json` after it starts.
- `booking_history`: when each booking was made, paid and cancelled.
- On MongoDB Atlas, search also forgives small spelling mistakes. Other MongoDB servers find exact spellings only.
- When MongoDB is off or down, browsing, title search, booking and payment still work.

---

## ✉️ Emails (optional)

Create a free account at [brevo.com](https://www.brevo.com), verify a sender there, and set `MAIL_API_KEY`, `MAIL_FROM` and `SITE_URL` (the address of the website). Until then the site works without emails and does not offer "Forgot your password?".

- New users get a link to confirm their address. Tickets and refund messages only go to confirmed addresses.
- A link to choose a new password works once, and for 30 minutes. The page never says whether an account exists.
- Emails go through Brevo's web API, because Render's free plan blocks the usual mail ports. A failed email is tried three times and never holds up a booking. Those still waiting when the server stops are lost.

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
- After a push to `main`, Render waits for the tests on GitHub and then updates the backend. The tests can also publish the website once the repository has `VERCEL_ORG_ID`, `VERCEL_PROJECT_ID` (variables) and `VERCEL_TOKEN` (secret).

### Backups

`hosting/backup.ps1` saves the whole database in `backups/` (ignored by git) and keeps the newest 14 copies. It asks for the password. With `-PasswordFile <file>` it reads the line `DB_PASSWORD=...` from a private file instead, so that a daily task can run it.

```powershell
.\hosting\backup.ps1 -HostName <TiDB host> -User <TiDB user>
.\hosting\backup.ps1 -HostName <TiDB host> -User <TiDB user> -Restore .\backups\<file>.sql -Database silver_screen_restored
```

A restore only goes into a new database, never over the old one. Tested on 30 December 2026 with the live database: the copy went back into a second database on TiDB and into MySQL 8.4, and all 12 tables were identical both times. Before that, a copy of a MySQL database was restored and the backend started on it.

`mysqldump --single-transaction` does not work on TiDB: the `UNLOCK TABLES` that mysqldump sends ends the transaction there. On TiDB the script reads the database as it was at one moment through `tidb_snapshot`.

### Demo data

The migrations `V2`, `V4`, `V6` and `V7` add the demo movies, theatres and shows, and `V4` first deletes all shows. They stay because databases that already ran them check them on every start. For a real cinema, begin with an empty copy of the finished tables instead of these migrations.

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
