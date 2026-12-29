# BookMyShow Clone - Complete Architecture & Interview Guide

# Chapter 1: Project Overview & Architecture

Welcome to the BookMyShow Clone Documentation. This guide is designed to transform your understanding of the project from zero to Principal Architect level. You will learn every detail needed to not only understand the system but also defend its design decisions in technical interviews.

---

## 1.1 Business Requirements & Purpose

The **BookMyShow Clone** is a full-stack movie booking platform that replicates the core functionalities of the popular Indian ticketing application, BookMyShow. The platform connects users with theatres and movie screenings, allowing them to browse movies, check showtimes, select specific seats, and complete a payment process to secure their booking.

### Core Objectives:
*   **User Management**: Enable users to register, log in, and manage their profiles securely.
*   **Catalog Browsing**: Allow users to browse movies currently showing, view details, and find theatres in specific cities (e.g., Hyderabad).
*   **Seat Reservation**: Provide a real-time visual representation of theatre seating, allowing users to pick specific seats.
*   **Concurrency Handling**: Prevent the "double-booking problem" where two users attempt to book the same seat simultaneously.
*   **Payment Processing**: Integrate a reliable, asynchronous workflow for processing payments and confirming tickets.
*   **Admin Dashboard**: Provide an interface for administrators to add new movies, theatres, screens, and schedule shows.

### Why this matters in an interview:
Interviewers often ask, *"What was the most complex business problem you solved?"* For this project, the answer is **Handling Concurrent Seat Bookings**. You must emphasize how you ensured data integrity when 100 users try to book the exact same 2 seats for the opening day of a blockbuster movie. (We will cover the Optimistic Locking and Redis caching solutions for this later).

---

## 1.2 High-Level System Architecture

The application follows a modern **Microservices-ready Monolithic Architecture** (often called a modular monolith) with separated frontend and backend, orchestrated via Docker.

### Architecture Diagram

```mermaid
graph TD
    Client[Browser / React SPA] -->|HTTPS / Port 3000| Nginx[Nginx Reverse Proxy]
    Nginx -->|API Requests / Port 8080| Backend[Spring Boot Application]
    
    subgraph Spring Boot Backend
        Auth[Security & JWT]
        Controllers[REST Controllers]
        Services[Business Logic Layer]
        Repos[Spring Data JPA Repositories]
        
        Auth --> Controllers
        Controllers --> Services
        Services --> Repos
    end
    
    Services -->|Read/Write Cache| Redis[(Redis Cache)]
    Services -->|Publish Events| Kafka[Kafka Message Broker]
    Repos -->|JPA/Hibernate| MySQL[(MySQL Database)]
    
    Kafka -->|Consume Events| AsyncWorkers[Notification/Analytics Listeners]
    
    Prometheus[Prometheus] -->|Scrape Metrics| Backend
    Grafana[Grafana Dashboard] -->|Visualize| Prometheus
```

### Data Flow Explained:
1.  **Client Request**: A user interacts with the React frontend. Axios sends an HTTP REST request to the backend.
2.  **Reverse Proxy**: In a production setup, Nginx routes the traffic to the appropriate container.
3.  **Security Filter Chain**: The Spring Boot backend intercepts the request. The JWT Authentication Filter validates the token. If valid, the request proceeds.
4.  **Controller Layer**: The `@RestController` maps the URL endpoint and delegates the payload (DTO) to the Service layer.
5.  **Service Layer**: This is where the core business logic resides (e.g., validating if a seat is available).
    *   *Cache Check*: It may query Redis first for high-traffic data (like a movie list).
6.  **Repository Layer**: If data isn't cached or needs to be written, the Service calls the JPA Repository.
7.  **Database**: Hibernate translates the Java method into an SQL query executed against the MySQL database.
8.  **Message Broker**: Upon successful booking or payment, the Service publishes an event to a Kafka topic for asynchronous processing (like sending an email or generating a PDF ticket), ensuring the main thread is not blocked.

---

## 1.3 Technology Stack Deep Dive

Here is the complete technology stack. You must be prepared to answer **"Why did you choose this technology over alternative X?"**

### 1.3.1 Backend Stack
*   **Java 17**: The core programming language. Chosen for its robust ecosystem, strong typing, and new features like records, switch expressions, and better garbage collection (G1/ZGC) which improve application performance.
*   **Spring Boot 3.3.5**: The primary framework.
    *   *Why?* It removes boilerplate configuration (auto-configuration), provides embedded servers (Tomcat), and accelerates development of enterprise-grade REST APIs compared to vanilla Spring or Java EE.
*   **Spring Security & JWT (JSON Web Tokens)**: Used for authentication and authorization.
    *   *Why JWT?* JWT is stateless. The server doesn't need to store session data in memory or a database, making the application easily scalable horizontally across multiple server instances.
*   **Spring Data JPA & Hibernate**: The ORM (Object-Relational Mapping) framework.
    *   *Why?* It abstracts away complex raw JDBC SQL queries. Developers interact with Java objects (Entities) and Interfaces, while Hibernate generates optimized SQL.
*   **MySQL 8.0**: The primary relational database.
    *   *Why relational?* A movie booking system requires strict ACID properties (Atomicity, Consistency, Isolation, Durability). Transactions are critical when money and exact seat inventory are involved. NoSQL (like MongoDB) is less suited for complex multi-table joins (Users -> Bookings -> Seats -> Shows -> Movies).

### 1.3.2 Infrastructure & Messaging
*   **Redis 7**: In-memory data structure store used as a distributed cache.
    *   *Why?* Reading movie details or theatre layouts from the disk-based MySQL database for every user is slow. Redis stores this in RAM, providing sub-millisecond response times for read-heavy operations, significantly reducing database load.
*   **Apache Kafka & Zookeeper**: Distributed event streaming platform.
    *   *Why?* Used for asynchronous processing. When a user books a ticket, the API responds immediately. Sending the confirmation email or generating the ticket PDF is pushed to a Kafka topic and processed in the background by a separate consumer. This decouples services and improves API latency.
*   **Flyway**: Database migration tool.
    *   *Why?* It versions database schemas (V1__init.sql, V2__seed.sql). It ensures that all developers and production environments have the exact same database structure, eliminating "it works on my machine" issues.
*   **Docker & Docker Compose**: Containerization.
    *   *Why?* It packages the application and its dependencies (MySQL, Redis, Kafka, Node) into isolated containers. `docker-compose up` spins up the entire complex infrastructure in one command.

### 1.3.3 Resilience & Monitoring
*   **Resilience4j**: A lightweight fault tolerance library.
    *   *Why?* Used for implementing Circuit Breakers and Retries. If a third-party payment gateway goes down, the circuit breaker stops sending requests, preventing cascading failures across the system.
*   **Prometheus & Grafana**: Monitoring and observability stack.
    *   *Why?* Spring Boot Actuator exposes metrics (memory usage, API response times). Prometheus scrapes and stores these metrics. Grafana provides beautiful visual dashboards and alerts so you know *before* the application crashes.

### 1.3.4 Frontend Stack
*   **React 18 & Vite**: The UI library and build tool.
    *   *Why Vite?* Vite provides near-instant Hot Module Replacement (HMR) and significantly faster build times compared to Create React App (Webpack).
*   **Redux Toolkit (RTK)**: Global state management.
    *   *Why?* Manages complex client-side state across multiple components (e.g., storing the user's JWT token, the currently selected seats, and the booking progress).
*   **Axios**: Promise-based HTTP client used with Interceptors to automatically attach the JWT token to every outgoing request.
*   **React Router**: Handles Client-Side Routing for a seamless Single Page Application (SPA) experience without page reloads.

---
> [!TIP]
> **Interview Strategy**
> When asked about the architecture, draw or explain the flow from left to right (Client -> Proxy -> App -> DB). Emphasize how caching (Redis) handles read-heavy loads (browsing movies) while RDBMS (MySQL) ensures consistency for write-heavy, transactional loads (booking seats).

*(End of Chapter 1)*


<div style="page-break-after: always;"></div>

# Chapter 2: Database Schema & Entity Relationships

The foundation of the BookMyShow clone is its highly normalized relational database schema. Since money and inventory (seats) are involved, data integrity is paramount. This chapter breaks down the database design, JPA entity mappings, and relationships.

---

## 2.1 Entity Relationship (ER) Diagram

```mermaid
erDiagram
    USERS ||--o{ BOOKINGS : places
    MOVIES ||--o{ SHOWS : features
    THEATRES ||--o{ SCREENS : contains
    SCREENS ||--o{ SEATS : has
    SCREENS ||--o{ SHOWS : hosts
    SHOWS ||--o{ SHOW_SEAT_INVENTORY : "tracks availability of"
    SEATS ||--o{ SHOW_SEAT_INVENTORY : "is mapped to"
    SHOWS ||--o{ BOOKINGS : "has bookings"
    BOOKINGS ||--o{ BOOKING_SEATS : contains
    SEATS ||--o{ BOOKING_SEATS : "is reserved as"
    BOOKINGS ||--|| PAYMENTS : generates
```

---

## 2.2 Table and Entity Breakdown

The backend maps these tables using Hibernate/JPA. All entities inherit from a mapped superclass `BaseEntity` which automatically handles auditing (`createdAt`, `updatedAt`).

### 2.2.1 `users` Table
*   **Purpose**: Stores registered users and administrators.
*   **Columns**: `id`, `name`, `email` (UNIQUE), `password` (BCrypt encoded), `role` (USER/ADMIN), `is_active`.
*   **Entity Mapping (`UserEntity.java`)**: 
    *   No complex relationships managed here directly to avoid loading all user bookings whenever a user is fetched (lazy loading is applied from the booking side).
*   **Interview Focus**: How are passwords stored? Answer: BCrypt hashing via `PasswordEncoder` interface in Spring Security. Never store plain text.

### 2.2.2 `movies` Table
*   **Purpose**: Master catalog of all movies.
*   **Columns**: `id`, `title`, `description`, `duration_minutes`, `language`, `genre`, `release_date`, `active`.
*   **Entity Mapping (`MovieEntity.java`)**:
    *   `@OneToMany(mappedBy = "movie", cascade = CascadeType.ALL)` to `ShowEntity`.
    *   *Note*: When a movie is deleted or deactivated, its shows can be cascaded.

### 2.2.3 `theatres` & `screens` Tables
*   **Purpose**: A Theatre (e.g., "PVR Cinemas, Hyderabad") has multiple Screens (e.g., "Screen 1", "IMAX").
*   **Relationships**:
    *   Theatre `1:N` Screen. Mapped with `@OneToMany` in Theatre, and `@ManyToOne` with `@JoinColumn(name="theatre_id")` in Screen.

### 2.2.4 `seats` Table
*   **Purpose**: Physical seat layout for a specific screen. Example: Screen 1 has Row A, Seat 1.
*   **Columns**: `id`, `screen_id`, `seat_row`, `seat_number`, `seat_type` (REGULAR, PREMIUM, RECLINER).
*   **Constraint**: `UNIQUE(screen_id, seat_row, seat_number)` ensures no two identical seats exist in a screen.

### 2.2.5 `shows` Table
*   **Purpose**: Represents a specific screening of a Movie at a specific Screen at a specific time.
*   **Columns**: `id`, `movie_id`, `screen_id`, `show_start_time`, `show_end_time`, `base_price`, `status`.
*   **Relationships**: `@ManyToOne` to Movie and Screen.

### 2.2.6 `show_seat_inventory` Table (CRITICAL)
*   **Purpose**: This is the most important table for concurrency. It maps a `Seat` to a `Show` and tracks its current status (AVAILABLE, LOCKED, BOOKED).
*   **Columns**: `id`, `seat_id`, `show_id`, `status`, `lock_expires_at`, `version`.
*   **Concurrency Handling**:
    *   Notice the `version` column. This is used for **Optimistic Locking** via JPA's `@Version` annotation.
    *   When two users try to lock the exact same seat simultaneously, Hibernate checks the version. The first user's transaction increments the version to 1. The second user's transaction sees the database has version 1 but it expects version 0. It throws an `OptimisticLockException`, which we catch and tell the second user "Seat already booked/locked."
*   **Temporary Locks**: When a user selects a seat, status becomes `LOCKED` and `lock_expires_at` is set (e.g., 10 minutes from now). If payment isn't completed, a scheduled cron job (or Redis TTL) resets it to `AVAILABLE`.

### 2.2.7 `bookings`, `booking_seats`, & `payments`
*   **Purpose**: Transactional records of a user's purchase.
*   **Relationships**:
    *   User `1:N` Bookings
    *   Booking `1:N` BookingSeats
    *   Booking `1:1` Payment
*   **Workflow**: Once a Payment status changes to `SUCCESS`, the Booking status changes to `CONFIRMED`, and the corresponding `ShowSeatInventory` statuses change from `LOCKED` to `BOOKED`.

---

## 2.3 JPA / Hibernate Annotations Explained

When explaining this in an interview, mention the following annotations you used and *why*:

1.  **`@Entity` & `@Table`**: Marks a POJO as a JPA entity and maps it to a specific table.
2.  **`@Id` & `@GeneratedValue(strategy = GenerationType.IDENTITY)`**: Uses MySQL's AUTO_INCREMENT for primary keys.
3.  **`@ManyToOne(fetch = FetchType.LAZY)`**: **Crucial best practice.** By default, ManyToOne is EAGER, which causes the "N+1 SELECT problem". Always use LAZY so related entities are only fetched when their getter is explicitly called.
4.  **`@OneToMany(mappedBy = "...", cascade = CascadeType.ALL)`**: Defines the inverse side of a relationship. `cascade` ensures that if a parent (Booking) is saved, its children (BookingSeats) are saved automatically without needing separate repository calls.
5.  **`@Version`**: Used on `ShowSeatInventoryEntity` for Optimistic Locking.
6.  **`@Enumerated(EnumType.STRING)`**: Used for enums like `SeatType` or `PaymentStatus`. Storing as strings instead of ordinals (0, 1, 2) prevents data corruption if enum values are reordered in the Java code later.

---
> [!WARNING]
> **Common Interview Mistake**
> Do not say you handle the "double booking problem" by putting a synchronized block around the method or using `@Transactional(isolation = Isolation.SERIALIZABLE)`. This kills application performance and scalability (synchronized only works on one JVM instance, not across a cluster). The correct answer is **Optimistic Locking at the database row level** combined with a distributed lock (like Redis) if required.

*(End of Chapter 2)*


<div style="page-break-after: always;"></div>

# Chapter 3: Backend Deep Dive (Spring Boot)

This chapter explains the Spring Boot application structure, from how it starts to the security, caching, and message broker configurations.

---

## 3.1 Project Startup & Bean Initialization

When you run `docker compose up` or `mvn spring-boot:run`, the application starts. The entry point is `BookmyshowApplication.java`, annotated with `@SpringBootApplication`.

### The Startup Sequence:
1.  **Dependency Injection Container**: Spring creates the ApplicationContext and begins component scanning (finding all `@RestController`, `@Service`, `@Repository`, and `@Configuration` classes).
2.  **Database Connection**: Spring reads `application.yml`, connects to MySQL, and triggers **Flyway** to run any pending SQL migration scripts (V1 through V9).
3.  **Security Initialization**: The `SecurityBeansConfig` and `ApplicationSecurityConfig` initialize the `SecurityFilterChain`, `PasswordEncoder`, and `AuthenticationManager`.
4.  **Kafka & Redis**: Connection pools to Redis and Kafka are established based on properties.
5.  **Data Seeding**: The `DataInitializer` class runs. It creates the admin account from `ADMIN_EMAIL` and `ADMIN_PASSWORD` in `.env`, if they are set and the account does not exist yet.
6.  **Embedded Server**: Tomcat starts on port 8080.

---

## 3.2 Package Structure

The project follows a strict Layered Architecture.

*   `com.bookmyshow.controller`: Exposes REST APIs. Deals purely with HTTP requests and responses (DTOs).
*   `com.bookmyshow.service`: Contains business logic. Handles transactions (`@Transactional`).
*   `com.bookmyshow.repository`: Interfaces extending `JpaRepository`. Handles database queries.
*   `com.bookmyshow.entity`: JPA mapped classes representing database tables.
*   `com.bookmyshow.dto`: Data Transfer Objects for API requests/responses. Prevents over-posting attacks and hides internal entity structures.
*   `com.bookmyshow.security`: JWT filter and Spring Security configurations.
*   `com.bookmyshow.config`: Global configurations (Scheduling, Retry mechanisms).
*   `com.bookmyshow.exception`: Custom exceptions and the Global Exception Handler (`@RestControllerAdvice`).
*   `com.bookmyshow.kafka`: Producers and consumers for asynchronous events.
*   `com.bookmyshow.cache`: Redis caching configurations.

---

## 3.3 Security Flow (Spring Security & JWT)

The application secures APIs using stateless JWT authentication.

### Key Classes:
1.  **`ApplicationSecurityConfig`**: Defines the `SecurityFilterChain`. It configures CORS, disables CSRF (since we use tokens, not cookies), sets session management to `STATELESS`, and defines which endpoints are public (`/movies/**`, `/auth/**`) vs protected.
2.  **`JwtAuthenticationFilter`**: Extends `OncePerRequestFilter`. Intercepts every incoming HTTP request.
    *   Extracts the `Authorization: Bearer <token>` header.
    *   Validates the token signature and expiration using `JwtService`.
    *   If valid, it extracts the username (email), loads the user via `ApplicationUserDetailsService`, and sets the `UsernamePasswordAuthenticationToken` in the `SecurityContextHolder`.
3.  **`JwtService`**: Handles token generation and validation using the `io.jsonwebtoken` library and a secret key.
4.  **`ApplicationUserDetailsService`**: Implements Spring Security's `UserDetailsService`. Loads a user from the database by email for authentication.

### Why Stateless?
Interviewers will ask why you chose JWT over standard JSESSIONID cookies.
*   **Answer**: JWT is stateless. If we deploy 5 instances of our backend behind a load balancer, any instance can validate the token without needing to look up a session in a shared database or memory. It makes scaling horizontally trivial.

---

## 3.4 Caching Strategy (Redis)

To handle high traffic (like when a popular movie's tickets open), read-heavy APIs are cached using Redis.

*   **Cache Hit**: User requests `/movies`. The service checks Redis (`@Cacheable(value = "movies")`). Data is found and returned instantly (sub-millisecond). Database is untouched.
*   **Cache Miss**: User requests `/movies`. Redis is empty. The service queries MySQL, returns the data, and Spring automatically stores it in Redis for subsequent requests.
*   **Cache Eviction**: When an Admin adds a new movie, the `@CacheEvict(value = "movies", allEntries = true)` annotation clears the Redis cache. The next request will result in a cache miss, loading the fresh data.

---

## 3.5 Asynchronous Processing (Kafka)

Kafka is used to decouple heavy or external operations from the main API thread.

*   **Producer**: When a payment succeeds, the `PaymentService` publishes a message to a Kafka topic (e.g., `ticket-confirmation-topic`). The API immediately returns `200 OK` to the user, making the booking feel instantaneous.
*   **Consumer**: A background listener (`@KafkaListener`) picks up the message, generates the PDF ticket, and sends an email to the user.
*   **Why Kafka?**: If the email service goes down, Kafka retains the messages. Once the email service recovers, it processes the backlog. No tickets are lost.

---

## 3.6 Design Patterns Utilized

1.  **Layered Architecture**: Controllers -> Services -> Repositories. Provides separation of concerns.
2.  **DTO (Data Transfer Object)**: Maps internal entities to API payloads. Prevents exposing sensitive fields like `password` or `version`.
3.  **Singleton Pattern**: Spring manages all `@Service` and `@Controller` classes as singletons by default, saving memory.
4.  **Strategy Pattern**: Spring Security uses this for `PasswordEncoder` (we chose BCrypt, but could easily swap it).
5.  **Repository Pattern**: Spring Data JPA abstracts data access. We just define interfaces; Spring provides the implementation at runtime.

*(End of Chapter 3)*


<div style="page-break-after: always;"></div>

# Chapter 4: Feature & Workflow Analysis

This chapter breaks down the core features of the BookMyShow clone, explaining the complete end-to-end flow from the browser down to the database.

---

## 4.1 Feature Breakdown

1.  **User Authentication (Login & Registration)**
2.  **Movie & Theatre Browsing**
3.  **Seat Selection & Inventory Locking**
4.  **Booking & Payment Processing**
5.  **Ticket Generation & Notification**

---

## 4.2 Workflow: User Login

**Purpose**: Authenticate a user and provide a JWT token for subsequent protected requests.

**Flow**:
1.  **Browser (React)**: User enters email and password on `/login`.
2.  **Axios**: Makes a `POST` request to `/auth/login` with the credentials.
3.  **Backend Controller (`AuthController`)**: Receives the `AuthRequestDTO`.
4.  **Spring Security Authentication Manager**: Attempts to authenticate using the provided credentials against the `ApplicationUserDetailsService`.
5.  **Database Query (`UserRepository`)**: Looks up the user by email.
6.  **Password Verification**: Compares the hashed password in the DB with the provided password using BCrypt.
7.  **JWT Generation (`JwtService`)**: If successful, a JWT token is generated containing the user's email and role.
8.  **Response**: Controller returns the JWT token and user details to the frontend.
9.  **React (Redux)**: The `authSlice` stores the token in state (and typically `localStorage`). The user is redirected to the dashboard.

---

## 4.3 Workflow: Movie & Theatre Browsing

**Purpose**: Display available movies and theaters without requiring authentication.

**Flow**:
1.  **Browser (React)**: User visits the homepage (`/movies`).
2.  **Axios**: Makes a `GET` request to `/movies`.
3.  **Backend Controller (`MovieController`)**: Receives the request.
4.  **Service Layer (`MovieService`)**:
    *   *Check Cache*: Is there a Redis key for `movies`?
    *   If Yes -> Return from cache immediately.
    *   If No -> Call `MovieRepository.findByActiveTrue()`.
5.  **Database Query**: Selects all active movies from the `movies` table.
6.  **Response**: List of `MovieResponseDTO` is returned to the frontend.
7.  **React**: Maps over the list and renders the movie poster components.

---

## 4.4 Workflow: Seat Selection & Inventory Locking (Critical)

**Purpose**: Allow a user to select specific seats for a show and temporarily lock them so others cannot book them. This is where **Optimistic Locking** comes into play.

**Flow**:
1.  **Browser (React)**: User selects a movie, show, and clicks on 2 seats in the visual layout.
2.  **Axios**: Makes a `POST` request to `/bookings` containing the `showId` and a list of `seatIds`. *The JWT token is attached via Axios interceptor.*
3.  **Security Filter**: `JwtAuthenticationFilter` validates the token and sets the user context.
4.  **Backend Controller (`BookingController`)**: Receives the `BookingRequestDTO`.
5.  **Service Layer (`BookingService.initiateBooking`)**:
    *   Fetch the `UserEntity` based on the JWT context.
    *   Fetch the `ShowEntity`.
    *   **The Critical Step**: Iterate through requested `seatIds`. For each seat, find its `ShowSeatInventoryEntity`.
    *   Check if status is `AVAILABLE`. If it is `LOCKED` or `BOOKED`, throw an exception.
    *   If `AVAILABLE`, change status to `LOCKED`, set `lockExpiresAt` to (Current Time + 10 mins).
6.  **Database Transaction (`@Transactional`)**:
    *   Hibernate attempts to UPDATE the `show_seat_inventory` table.
    *   **Optimistic Locking Check**: Hibernate includes `WHERE version = X` in the update query. If the version in the database doesn't match the entity in memory (meaning another transaction updated it a millisecond ago), an `OptimisticLockException` is thrown.
    *   The transaction is rolled back, and the user receives an error: "Seats no longer available."
7.  **Booking Creation**: If locks succeed, a `BookingEntity` is created with status `INITIATED` and total price calculated. `BookingSeatEntity` records are created.
8.  **Response**: The generated `bookingReference` and total amount are returned.
9.  **React**: Navigates to the payment confirmation page.

---

## 4.5 Workflow: Payment Processing & Confirmation

**Purpose**: Process the payment and finalize the booking.

**Flow**:
1.  **Browser (React)**: User confirms payment details and clicks "Pay".
2.  **Axios**: Makes a `POST` request to `/payments` with `bookingId` and `paymentMethod`.
3.  **Controller (`PaymentController`)**: Receives the request.
4.  **Service Layer (`PaymentService.processPayment`)**:
    *   Fetch the `BookingEntity`. Check if it is still `INITIATED`.
    *   *(Simulated Payment Gateway)*: In reality, this calls Stripe or Razorpay. Here, we simulate a successful payment.
    *   Create `PaymentEntity` with status `SUCCESS`.
    *   Update `BookingEntity` status to `CONFIRMED`.
    *   Update all associated `ShowSeatInventoryEntity` statuses from `LOCKED` to `BOOKED`.
5.  **Database Transaction**: Saves payment, booking, and finalizes inventory.
6.  **Kafka Publish**: `PaymentService` sends a `BookingConfirmationEvent` to the Kafka topic `ticket-confirmation-topic`.
7.  **Response**: Returns success to frontend.
8.  **React**: Redirects to a success page showing the ticket details.

---

## 4.6 Workflow: Ticket Generation (Asynchronous)

**Purpose**: Generate a ticket (e.g., PDF) and notify the user without slowing down the API response.

**Flow**:
1.  **Kafka Consumer (`NotificationListener`)**: Continuously listens to `ticket-confirmation-topic`.
2.  **Event Received**: Picks up the `BookingConfirmationEvent` containing `bookingId` and `userEmail`.
3.  **Processing**:
    *   Calls a reporting service to generate a PDF ticket.
    *   Uses an Email Service (like SendGrid or JavaMailSender) to email the ticket to `userEmail`.
4.  **Error Handling**: If the email service is down, Kafka handles retries based on consumer configuration.

*(End of Chapter 4)*


<div style="page-break-after: always;"></div>

# Chapter 5: API Documentation & Error Handling

This chapter details the REST API endpoints, their expected payloads (DTOs), and how the application handles errors globally.

---

## 5.1 Public APIs (No Authentication Required)

These endpoints are configured in `ApplicationSecurityConfig` to be accessible by anyone.

### 5.1.1 Authentication
*   **`POST /auth/register`**
    *   **Purpose**: Register a new user.
    *   **Request Body (`UserRequestDTO`)**: `{ "name": "John", "email": "john@ex.com", "password": "pass", "role": "USER" }`
    *   **Response (`UserResponseDTO`)**: `{ "id": 1, "name": "John", "email": "john@ex.com", "role": "USER" }`
*   **`POST /auth/login`**
    *   **Purpose**: Authenticate and retrieve a JWT.
    *   **Request Body (`AuthRequestDTO`)**: `{ "email": "john@ex.com", "password": "pass" }`
    *   **Response (`AuthResponseDTO`)**: `{ "token": "eyJh...", "user": { ... } }`

### 5.1.2 Catalog (Movies & Theatres)
*   **`GET /movies`**
    *   **Purpose**: Fetch all active movies. *Cached in Redis.*
    *   **Response**: `[ { "id": 1, "title": "Inception", "genre": "Sci-Fi", ... } ]`
*   **`GET /movies/{id}`**
    *   **Purpose**: Fetch details of a specific movie.
*   **`GET /theatres?city={city}`**
    *   **Purpose**: Fetch theatres in a specific city.
*   **`GET /shows?movieId={id}`**
    *   **Purpose**: Fetch upcoming shows for a given movie.
*   **`GET /screens/{sid}/shows/{showId}/seats`**
    *   **Purpose**: Critical endpoint. Returns the seat map (layout) for a specific show, including the current `AVAILABLE`, `LOCKED`, or `BOOKED` status of every seat from the `show_seat_inventory` table.

---

## 5.2 Protected APIs (JWT Required)

These endpoints require a valid JWT token in the `Authorization: Bearer <token>` header.

### 5.2.1 Bookings
*   **`POST /bookings`**
    *   **Purpose**: Initiate a booking and lock seats.
    *   **Request Body (`BookingRequestDTO`)**: `{ "showId": 10, "seatIds": [101, 102] }`
    *   **Response (`BookingResponseDTO`)**: `{ "bookingReference": "BMS-1234", "status": "INITIATED", "totalAmount": 500.00 }`
*   **`GET /bookings`**
    *   **Purpose**: Fetch booking history for the currently authenticated user.

### 5.2.2 Payments
*   **`POST /payments`**
    *   **Purpose**: Process a payment for an initiated booking.
    *   **Request Body (`PaymentRequestDTO`)**: `{ "bookingId": 5, "paymentMethod": "UPI" }`
    *   **Response (`PaymentResponseDTO`)**: `{ "status": "SUCCESS", "transactionReference": "TXN-999" }`

---

## 5.3 Admin APIs (JWT + ADMIN Role Required)

Accessible only by users where `role == "ADMIN"`.

*   **`POST /movies`**: Create a new movie. (Triggers Redis cache eviction).
*   **`POST /theatres`**: Add a new theatre.
*   **`POST /shows`**: Schedule a new show. This triggers a massive database operation where rows in `show_seat_inventory` are generated for *every* seat in the assigned screen for this new show.

---

## 5.4 Error Handling

The application uses Spring's `@RestControllerAdvice` to handle exceptions globally. This ensures that the frontend always receives a consistent JSON error format, rather than an ugly HTML stack trace.

### The Global Exception Handler (`GlobalExceptionHandler.java`)

```java
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleNotFound(ResourceNotFoundException ex) {
        return new ResponseEntity<>(new ErrorResponse(ex.getMessage(), 404), HttpStatus.NOT_FOUND);
    }

    @ExceptionHandler(OptimisticLockException.class)
    public ResponseEntity<ErrorResponse> handleOptimisticLock(OptimisticLockException ex) {
        return new ResponseEntity<>(new ErrorResponse("Seats are currently being booked by someone else. Please try again.", 409), HttpStatus.CONFLICT);
    }
    
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(error -> 
            errors.put(error.getField(), error.getDefaultMessage()));
        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
    }
}
```

### Custom Exceptions
*   **`ResourceNotFoundException`**: Thrown when a movie, theatre, or booking ID is not found. Returns HTTP 404.
*   **`SeatNotAvailableException`**: Thrown during booking if a seat is already LOCKED or BOOKED. Returns HTTP 400.
*   **`OptimisticLockException`** (JPA Native): Handled specifically to return HTTP 409 Conflict, informing the user of the concurrency issue.

### Data Validation
The application uses `spring-boot-starter-validation`. DTOs are annotated with `@NotBlank`, `@NotNull`, `@Min`, etc. 
When a request fails validation, the `handleValidationErrors` method intercepts it and returns a clean map of field names and error messages (HTTP 400).

*(End of Chapter 5)*


<div style="page-break-after: always;"></div>

# Chapter 6: Frontend Deep Dive (React)

The frontend is a Single Page Application (SPA) built with React 18, Vite, Redux Toolkit, and React Router. It consumes the Spring Boot REST APIs.

---

## 6.1 React Architecture & Component Tree

The application is structured by features rather than by file types (e.g., placing all components related to "Movies" in one folder rather than having one giant `components` folder).

### Key Pages:
*   **`MoviesPage`**: The landing page. Fetches and displays a grid of movies.
*   **`MovieDetailPage`**: Shows detailed info about a movie and lists available theatres/shows.
*   **`SeatSelectionPage`**: The most complex component. Renders the interactive seating layout based on the `screen_id` and `show_id`.
*   **`BookingConfirmPage`**: Order summary and payment simulation.
*   **`MyBookingsPage`**: Lists user's past and present bookings.
*   **`AdminPage`**: (Protected route) Form interfaces to create movies and theatres.

---

## 6.2 State Management (Redux Toolkit)

Redux Toolkit (RTK) manages global state that needs to be accessed by multiple, non-child components.

### 6.2.1 `authSlice`
*   **State**: `{ token: string | null, user: object | null, loading: boolean, error: string }`
*   **Purpose**: Stores the JWT token. 
*   **Persistence**: Typically, the token is also saved to `localStorage` so the user remains logged in after a page refresh. When the app loads, Redux initializes by reading from `localStorage`.

### 6.2.2 `movieSlice`
*   **State**: `{ movies: [], selectedMovie: {}, loading: boolean }`
*   **Purpose**: Caches the list of movies on the client side so navigating back to the homepage doesn't require another API call immediately.

### 6.2.3 `bookingSlice`
*   **State**: `{ selectedSeats: [], currentShow: {}, totalAmount: number }`
*   **Purpose**: Highly critical. As the user clicks seats in the `SeatSelectionPage`, their IDs are pushed into `selectedSeats`. This state is passed to the `BookingConfirmPage` to calculate the final price and initiate the API call.

---

## 6.3 API Integration (Axios & Interceptors)

All HTTP requests are made using Axios.

### The Axios Interceptor
To access protected endpoints, the JWT token must be sent in the `Authorization` header. Instead of manually adding it to every single Axios call, we use an interceptor.

```javascript
import axios from 'axios';
import { store } from '../redux/store'; // Access Redux store directly

const apiClient = axios.create({
    baseURL: 'http://localhost:3001', // Backend URL
});

apiClient.interceptors.request.use(
    (config) => {
        // Get token from Redux state
        const token = store.getState().auth.token;
        if (token) {
            config.headers['Authorization'] = `Bearer ${token}`;
        }
        return config;
    },
    (error) => {
        return Promise.reject(error);
    }
);

export default apiClient;
```

---

## 6.4 React Router & Protected Routes

React Router handles navigation. We have public routes and protected routes.

### Protected Route Wrapper
A custom `<ProtectedRoute>` component wraps routes that require login.

```javascript
const ProtectedRoute = ({ children }) => {
    const token = useSelector((state) => state.auth.token);
    
    if (!token) {
        // Not logged in, redirect to login page with the return URL
        return <Navigate to="/login" replace />;
    }
    return children;
};

// Usage in App.jsx:
// <Route path="/my-bookings" element={
//     <ProtectedRoute>
//         <MyBookingsPage />
//     </ProtectedRoute>
// } />
```

---

## 6.5 Handling the Seat Map (UI Logic)

The seat map is an array of objects fetched from the API. The API returns seats with statuses (`AVAILABLE`, `LOCKED`, `BOOKED`).

### Rendering Logic:
1.  **Group by Row**: The flat array of seats is grouped by `seat_row` (e.g., all 'A' seats, all 'B' seats).
2.  **Color Coding**: 
    *   `AVAILABLE`: White/Grey (Clickable).
    *   `LOCKED`: Yellow/Orange (Unclickable, someone is currently buying it).
    *   `BOOKED`: Red/Greyed out (Unclickable, already sold).
    *   `SELECTED`: Green (Currently selected by *this* user).
3.  **Click Handler**: Clicking an `AVAILABLE` seat dispatches an action to Redux `bookingSlice` to toggle the seat in the `selectedSeats` array.

*(End of Chapter 6)*


<div style="page-break-after: always;"></div>

# Chapter 7: Deployment & Improvements

This chapter covers how the application is containerized, deployed, monitored, and suggestions for future architectural improvements.

---

## 7.1 Docker & Docker Compose Setup

The entire application relies on `docker-compose.yml` to orchestrate multiple services so they can talk to each other over a shared Docker network.

### The Containers
1.  **`mysql-db`**: Runs MySQL 8.0. Maps port 3307 on the host to 3306 in the container to avoid conflicts if MySQL is already installed locally.
2.  **`redis-cache`**: Runs Redis for caching and temporary seat locks.
3.  **`zookeeper` & `kafka`**: Runs the messaging broker for async tasks.
4.  **`prometheus`**: Scrapes metrics from the Spring Boot Actuator endpoint (`/actuator/prometheus`).
5.  **`grafana`**: Connects to Prometheus to visualize memory usage, CPU, and API response times.
6.  **`backend`**: The Spring Boot app. It waits for MySQL and Kafka to be healthy before starting.
7.  **`frontend`**: (In production) served via an Nginx container.

### Startup Command
`docker-compose up -d` brings up the entire infrastructure in detached mode.

---

## 7.2 Monitoring (Actuator + Prometheus + Grafana)

Visibility is crucial in a production environment. 
1.  **Spring Boot Actuator**: Included in `pom.xml`. Exposes the `/actuator/health` and `/actuator/prometheus` endpoints.
2.  **Prometheus**: Configured via `prometheus.yml` to scrape the Spring Boot endpoint every 15 seconds.
3.  **Grafana**: You can import a JVM dashboard (like ID 4701) into Grafana to instantly see garbage collection rates, active threads, and HTTP request latencies.

---

## 7.3 Suggested Architectural Improvements

If asked in an interview, "How would you improve this system for scale?", here are the best answers:

### 1. Database Sharding & Read Replicas
*   **Current State**: Single MySQL database handles both reads and writes.
*   **Improvement**: Implement **Read Replicas**. All `GET` requests for movies and theatres can hit read-only database replicas. All `POST` (bookings, payments) hit the Master database. 
*   **Sharding**: If bookings grow massively, shard the `show_seat_inventory` table by `theatre_id` or `city`.

### 2. Distributed Locking (Redis instead of Optimistic Locking)
*   **Current State**: We use JPA `@Version` (Optimistic Locking). If 10,000 people try to book the same ticket, 9,999 of them will hit the database, and the database will throw an exception. This puts immense load on the database.
*   **Improvement**: Use **Redis Distributed Locks (Redisson)**. When a user clicks a seat, lock it in Redis *before* hitting the database. If it's locked in Redis, immediately return an error without ever querying MySQL.

### 3. Microservices Migration
*   **Current State**: Monolith. If the notification service consumes too much CPU, the whole booking system slows down.
*   **Improvement**: Split into microservices:
    *   `Catalog Service`: Handles movies, theatres.
    *   `Booking Service`: Handles inventory and locking.
    *   `Payment Service`: Handles transactions.
    *   `Notification Service`: Handles emails/tickets.

### 4. Search Optimization
*   **Current State**: `LIKE %title%` query in MySQL for searching movies. Slow for large datasets.
*   **Improvement**: Integrate **Elasticsearch**. Sync movie data from MySQL to Elasticsearch via Kafka or Logstash. Elasticsearch provides lightning-fast fuzzy text searching.

*(End of Chapter 7)*


<div style="page-break-after: always;"></div>

# Chapter 8: Interview Preparation Guide

This section is your ultimate cheat sheet for defending this project in an interview. It contains the most common questions interviewers ask when you put a "BookMyShow Clone" on your resume.

---

## 8.1 System Design & Architecture Questions

**Q1: Why did you choose a Monolithic architecture over Microservices?**
*   **Expected Answer**: "For the initial scope of the project, a modular monolith using Spring Boot provided the fastest time to market while keeping deployment simple. However, the architecture is 'microservices-ready'. By decoupling async tasks via Kafka and separating frontend/backend, we can easily break out the Booking or Payment modules into independent services when traffic scales."

**Q2: How would you scale this application to handle Avengers: Endgame ticket sales?**
*   **Expected Answer**:
    1.  Implement **Read Replicas** for MySQL to handle heavy read traffic (people browsing shows).
    2.  Use **Redis Distributed Locks** instead of DB locks to prevent the DB from being overwhelmed by simultaneous booking attempts.
    3.  Horizontally scale the Spring Boot instances behind an AWS ALB (Application Load Balancer).
    4.  Put a CDN (Cloudflare) in front of the React app to cache static assets and movie posters.

**Q3: Why use Kafka? Why not just execute the email sending in the same thread?**
*   **Expected Answer**: "Sending an email or generating a PDF takes time (e.g., 2-3 seconds) and relies on external third-party services. If we do this synchronously, the user's browser hangs waiting for the response. By pushing an event to Kafka, the API returns instantly, and the email is processed asynchronously, vastly improving user experience and API latency."

---

## 8.2 Spring Boot & Java Questions

**Q4: Explain the Bean Lifecycle in your Spring Boot application.**
*   **Expected Answer**: "Spring instantiates the bean, injects dependencies (constructor injection is used in this project), calls `@PostConstruct` methods if any, and makes the bean available in the ApplicationContext. On shutdown, it calls `@PreDestroy`."

**Q5: What is the purpose of `@RestControllerAdvice`?**
*   **Expected Answer**: "It provides global exception handling. Instead of having `try-catch` blocks in every controller, any exception thrown in the service layer is caught here. It maps the exception to a standardized `ErrorResponse` DTO and sets the appropriate HTTP status code (e.g., 404 for NotFound, 400 for Validation)."

**Q6: Why do you use DTOs instead of returning Entities directly?**
*   **Expected Answer**: "Entities are mapped directly to database tables. Returning them exposes our database schema to the client. It also risks exposing sensitive data (like `password` in `UserEntity`). DTOs allow us to decouple the API contract from the database schema and prevent Over-Posting attacks."

---

## 8.3 Database, JPA, & Concurrency (The Most Important Section)

**Q7: How did you solve the Double Booking problem? Explain Optimistic Locking.**
*   **Expected Answer**: "I used JPA's `@Version` annotation on the `ShowSeatInventoryEntity`. When two users try to book the same seat simultaneously, they both read the row at Version 0. User A updates the status to LOCKED, and Hibernate increments the DB version to 1. User B then tries to update, but Hibernate's query is `UPDATE... WHERE version = 0`. Since the DB is now at version 1, no rows are updated, and JPA throws an `OptimisticLockException`. I catch this and tell User B the seat is taken."

**Q8: What is the N+1 SELECT problem and did you face it?**
*   **Expected Answer**: "It occurs when fetching a parent entity (like Theatre) triggers a separate SQL query to fetch its children (Screens) for *each* parent. By default, `@OneToMany` is Lazy, but `@ManyToOne` is Eager in JPA. I ensured all relationships use `FetchType.LAZY` and only used `JOIN FETCH` in custom JPQL queries when I explicitly needed the child data in a single query."

**Q9: Why use Flyway for database migrations?**
*   **Expected Answer**: "Without Flyway, if I add a new table, I have to manually send the SQL script to my team or run it on production. Flyway automates this. It tracks which migration scripts (V1, V2, etc.) have been executed in a schema history table, ensuring the database structure is perfectly synchronized across all environments."

---

## 8.4 Security (Spring Security & JWT)

**Q10: Explain the complete flow of your JWT implementation.**
*   **Expected Answer**: "When a user logs in, I verify their password using `BCrypt`. If valid, I generate a JWT using the `jjwt` library, setting the subject to their email and signing it with a secret key. I send this token to the frontend. The frontend sends it back in the `Authorization` header for protected APIs. My `JwtAuthenticationFilter` intercepts the request, extracts the token, verifies the signature, and sets the `SecurityContext`."

**Q11: How do you handle JWT expiration or logout?**
*   **Expected Answer**: "Currently, tokens expire after a set time. Since JWTs are stateless, true invalidation (logout) requires either removing the token from the client-side (local storage) or implementing a Token Blacklist in Redis where we store revoked tokens until they naturally expire."

---

## 8.5 Frontend (React & Redux)

**Q12: Why use Redux Toolkit instead of React Context API?**
*   **Expected Answer**: "Context API is great for low-frequency updates like theme (light/dark). However, for complex state like the `bookingSlice` (which frequently updates arrays of selected seats) or authentication state accessed across the entire app, Redux Toolkit provides better performance (prevents unnecessary re-renders) and excellent debugging via Redux DevTools."

**Q13: How do you handle protected routes in React?**
*   **Expected Answer**: "I created a higher-order component (or wrapper component) called `<ProtectedRoute>`. It checks the Redux store for a valid JWT token. If it exists, it renders the `children`. If not, it uses React Router's `<Navigate>` to redirect the user to the `/login` page."

**Q14: Explain Axios Interceptors in your project.**
*   **Expected Answer**: "Instead of manually writing code to attach the `Authorization: Bearer <token>` header in every single API call (Booking, Payment, Profile), I configured an Axios Request Interceptor. It intercepts every outgoing request, grabs the token from the Redux store, and injects the header globally."

*(End of Chapter 8)*


<div style="page-break-after: always;"></div>

