package com.bookmyshow.support;

import com.bookmyshow.dto.*;
import com.bookmyshow.entity.*;
import com.bookmyshow.kafka.BookingEventProducer;
import com.bookmyshow.kafka.event.*;
import com.bookmyshow.repository.*;
import com.bookmyshow.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.support.NoOpCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Starts the app without Redis or Kafka and provides helpers to create test data. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(IntegrationTest.NoRedisOrKafka.class)
public abstract class IntegrationTest {

    protected static final String PASSWORD = "correct-password";

    @TestConfiguration
    static class NoRedisOrKafka {
        @Bean @Primary
        CacheManager noOpCacheManager() { return new NoOpCacheManager(); }

        @Bean @Primary
        BookingEventProducer silentEventProducer() {
            return new BookingEventProducer(null) {
                @Override public void publishBookingCreated(BookingCreatedEvent event) { }
                @Override public void publishPaymentCompleted(PaymentCompletedEvent event) { }
                @Override public void publishNotification(NotificationEvent event) { }
                @Override public void publishBookingCancelled(BookingCancelledEvent event) { }
            };
        }
    }

    @Autowired protected MockMvc mvc;
    @Autowired protected PasswordEncoder passwordEncoder;
    @Autowired protected userRepository users;
    @Autowired protected seatRepository seats;
    @Autowired protected showRepository shows;
    @Autowired protected bookingRepository bookings;
    @Autowired protected showSeatInventoryRepository inventory;
    @Autowired protected movieRepository movies;
    @Autowired protected screenRepository screens;
    @Autowired protected movieService movieService;
    @Autowired protected theatreService theatreService;
    @Autowired protected screenService screenService;
    @Autowired protected showService showService;
    @Autowired protected bookingService bookingService;
    @Autowired protected paymentService paymentService;
    @Autowired protected SeatLockCleanupService cleanupService;

    protected String newUser() {
        userEntity user = new userEntity();
        user.setName("Test User");
        user.setEmail(UUID.randomUUID() + "@example.com");
        user.setPassword(passwordEncoder.encode(PASSWORD));
        user.setRole(userRoleEnum.USER);
        return users.save(user).getEmail();
    }

    protected Long newMovie() {
        movieCreateRequestDto dto = new movieCreateRequestDto();
        dto.setTitle("Test Movie");
        dto.setDurationMinutes(120);
        dto.setLanguage("English");
        dto.setGenre("Drama");
        return movieService.create(dto).getId();
    }

    /** A screen with 2 rows of 3 seats. */
    protected Long newScreen() {
        theatreCreateRequestDto theatre = new theatreCreateRequestDto();
        theatre.setName("Test Theatre");
        theatre.setCity("Hyderabad");
        theatre.setAddress("Test Address");
        screenCreateRequestDto screen = new screenCreateRequestDto();
        screen.setTheatreId(theatreService.create(theatre).getId());
        screen.setName("Screen 1");
        screen.setTotalRows(2);
        screen.setTotalSeatsPerRow(3);
        return screenService.createScreen(screen).getId();
    }

    /** Saves a show and its seat inventory directly, without going through showService. */
    protected showEntity newShow(LocalDateTime start) {
        Long screenId = newScreen();
        showEntity show = new showEntity();
        show.setMovie(movies.findById(newMovie()).orElseThrow());
        show.setScreen(screens.findById(screenId).orElseThrow());
        show.setShowStartTime(start);
        show.setShowEndTime(start.plusHours(2));
        show.setBasePrice(new BigDecimal("100.00"));
        showEntity saved = shows.save(show);
        for (seatEntity seat : seats.findByScreenIdAndActiveTrue(screenId)) {
            showSeatInventoryEntity row = new showSeatInventoryEntity();
            row.setSeat(seat);
            row.setShow(saved);
            inventory.save(row);
        }
        return saved;
    }

    protected Long firstSeat(showEntity show) {
        return seats.findByScreenIdAndActiveTrue(show.getScreen().getId()).get(0).getId();
    }

    protected Long book(String email, Long showId, Long seatId) {
        bookingRequestDto dto = new bookingRequestDto();
        dto.setShowId(showId);
        dto.setSeatIds(List.of(seatId));
        return bookingService.initiateBooking(email, dto).getId();
    }

    protected paymentResponseDto pay(String email, Long bookingId) {
        paymentRequestDto dto = new paymentRequestDto();
        dto.setBookingId(bookingId);
        dto.setPaymentMethod(paymentMethodEnum.UPI);
        return paymentService.processPayment(email, dto);
    }

    protected showSeatInventoryEntity seatRow(showEntity show, Long seatId) {
        return inventory.findByShowIdAndSeatId(show.getId(), seatId).orElseThrow();
    }

    /** Moves the seat's 10-minute hold into the past. */
    protected void expireHold(showEntity show, Long seatId) {
        showSeatInventoryEntity row = seatRow(show, seatId);
        row.setLockExpiresAt(LocalDateTime.now().minusMinutes(1));
        inventory.save(row);
    }

    protected bookingStatusEnum statusOf(Long bookingId) {
        return bookings.findById(bookingId).orElseThrow().getBookingStatus();
    }
}
