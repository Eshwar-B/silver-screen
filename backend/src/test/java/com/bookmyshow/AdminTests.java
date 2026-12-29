package com.bookmyshow;

import com.bookmyshow.dto.MovieDetails;
import com.bookmyshow.dto.SalesReport;
import com.bookmyshow.dto.movieCreateRequestDto;
import com.bookmyshow.dto.showCreateRequestDto;
import com.bookmyshow.dto.theatreCreateRequestDto;
import com.bookmyshow.entity.*;
import com.bookmyshow.repository.paymentRepository;
import com.bookmyshow.repository.theatreRepository;
import com.bookmyshow.service.RefundService;
import com.bookmyshow.service.SalesReportService;
import com.bookmyshow.support.IntegrationTest;
import com.bookmyshow.util.IndiaTime;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Changing and removing things, cancelling a show, and the sales report (plan steps 6.7 to 6.9). */
class AdminTests extends IntegrationTest {

    @Autowired private paymentRepository payments;
    @Autowired private theatreRepository theatres;
    @Autowired private RefundService refunds;
    @Autowired private SalesReportService sales;
    @Autowired private ObjectMapper json;
    @Autowired private TransactionTemplate transaction;

    private showEntity show;
    private Long seat;

    @BeforeEach
    void setUp() {
        show = newShow(IndiaTime.now().plusDays(2).withNano(0));
        seat = firstSeat(show);
    }

    @ParameterizedTest
    @CsvSource({"POST,/movies", "PUT,/movies/1", "DELETE,/movies/1", "POST,/theatres", "PUT,/theatres/1", "DELETE,/theatres/1",
            "POST,/screens", "PUT,/screens/1", "DELETE,/screens/1", "POST,/shows", "PUT,/shows/1", "DELETE,/shows/1",
            "GET,/admin/sales", "PATCH,/movies/1"})
    void onlyTheAdminMayChangeThings(String method, String path) throws Exception {
        mvc.perform(request(HttpMethod.valueOf(method), path)).andExpect(status().isUnauthorized());
        mvc.perform(request(HttpMethod.valueOf(method), path).with(user("someone@example.com").roles("USER")))
                .andExpect(status().isForbidden());
    }

    @Test
    void aMovieCanBeChanged() throws Exception {
        Long id = show.getMovie().getId();
        movieCreateRequestDto movie = new movieCreateRequestDto();
        movie.setTitle("New Title");
        movie.setDurationMinutes(95);
        movie.setLanguage("Telugu");
        movie.setGenre("Comedy");
        movie.setDetails(new MovieDetails(List.of("Someone"), null, null));
        asAdmin("PUT", "/movies/" + id, movie).andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New Title")).andExpect(jsonPath("$.active").value(true));
        assertThat(movies.findById(id).orElseThrow().getDurationMinutes()).isEqualTo(95);

        movie.setTitle(" ");
        asAdmin("PUT", "/movies/" + id, movie).andExpect(status().isBadRequest());
        asAdmin("PUT", "/movies/999999", movie(show)).andExpect(status().isNotFound());
    }

    @Test
    void thingsWithPlannedShowsCannotBeRemoved() throws Exception {
        Long movie = show.getMovie().getId(), screen = show.getScreen().getId();
        Long theatre = screens.findById(screen).orElseThrow().getTheatre().getId();
        for (String path : List.of("/movies/" + movie, "/screens/" + screen, "/theatres/" + theatre)) {
            asAdmin("DELETE", path, null).andExpect(status().isConflict())
                    .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("still has 1 planned show")));
        }

        asAdmin("DELETE", "/shows/" + show.getId(), null).andExpect(status().isOk());
        asAdmin("DELETE", "/movies/" + movie, null).andExpect(status().isNoContent());
        asAdmin("DELETE", "/theatres/" + theatre, null).andExpect(status().isNoContent());

        assertThat(movieService.getAllActive()).noneMatch(m -> m.getId().equals(movie));
        assertThat(theatreService.getAll()).noneMatch(t -> t.getId().equals(theatre));
        assertThat(screens.findById(screen).orElseThrow().getActive()).isFalse();
        assertThat(theatres.findById(theatre).orElseThrow().getActive()).isFalse();
        assertThatThrownBy(() -> showService.create(showRequest(show, IndiaTime.now().plusDays(3)))).hasMessageContaining("was removed");
    }

    @Test
    void aTheatreAndAScreenCanBeRenamed() throws Exception {
        screenEntity screen = screens.findById(show.getScreen().getId()).orElseThrow();
        theatreCreateRequestDto theatre = new theatreCreateRequestDto();
        theatre.setName("New Name");
        theatre.setCity(" Pune ");
        theatre.setAddress("Somewhere");
        asAdmin("PUT", "/theatres/" + screen.getTheatre().getId(), theatre).andExpect(jsonPath("$.city").value("Pune"));
        asAdmin("PUT", "/screens/" + screen.getId(), java.util.Map.of("name", "Gold")).andExpect(jsonPath("$.name").value("Gold"));
        assertThat(showService.getById(show.getId())).satisfies(s -> {
            assertThat(s.getTheatreName()).isEqualTo("New Name");
            assertThat(s.getScreenName()).isEqualTo("Gold");
            assertThat(s.getCity()).isEqualTo("Pune");
        });
    }

    @Test
    void aShowCanBeChangedUntilSomeoneBooksIt() throws Exception {
        showCreateRequestDto change = showRequest(show, show.getShowStartTime().plusMinutes(30)); // overlaps only with itself
        change.setBasePrice(new BigDecimal("175"));
        asAdmin("PUT", "/shows/" + show.getId(), change).andExpect(status().isOk()).andExpect(jsonPath("$.basePrice").value(175));

        book(newUserFast(), show.getId(), seat);
        asAdmin("PUT", "/shows/" + show.getId(), change).andExpect(status().isConflict());
    }

    @Test
    void cancellingAShowRefundsEveryone() throws Exception {
        String alice = newUserFast(), bob = newUserFast();
        List<seatEntity> free = seats.findByScreenIdAndActiveTrue(show.getScreen().getId());
        Long paid = book(alice, show.getId(), seat), unpaid = book(bob, show.getId(), free.get(1).getId());
        pay(alice, paid);

        asAdmin("DELETE", "/shows/" + show.getId(), null).andExpect(status().isOk()).andExpect(jsonPath("$.cancelledBookings").value(2));
        refunds.refundPending();

        assertThat(statusOf(paid)).isEqualTo(bookingStatusEnum.CANCELLED);
        assertThat(statusOf(unpaid)).isEqualTo(bookingStatusEnum.CANCELLED);
        assertThat(payments.findByBookingId(paid).orElseThrow().getPaymentStatus()).isEqualTo(paymentStatusEnum.REFUNDED);
        assertThat(showService.getUpcomingByMovie(show.getMovie().getId())).isEmpty();
        assertThatThrownBy(() -> book(bob, show.getId(), seat)).hasMessageContaining("no longer be booked");
        asAdmin("DELETE", "/shows/" + show.getId(), null).andExpect(status().isConflict());
    }

    @Test
    void aBookingThatSawTheShowOpenJustBeforeItWasCancelledIsRefused() {
        String late = newUserFast();
        assertThatThrownBy(() -> transaction.executeWithoutResult(tx -> {
            assertThat(shows.findById(show.getId()).orElseThrow().getStatus()).isEqualTo(showStatusEnum.SCHEDULED);
            CompletableFuture.runAsync(() -> bookingService.cancelShow(show.getId())).join();
            book(late, show.getId(), seat);
        })).hasMessageContaining("no longer be booked");
        assertThat(seatRow(show, seat).getStatus()).isEqualTo(seatInventoryStatusEnum.AVAILABLE);
    }

    /** Six people book and pay while the admin cancels: nobody may be left with a seat or without their money. */
    @Test
    void bookingWhileTheShowIsCancelledLeavesNothingBehind() throws Exception {
        List<Long> ids = seats.findByScreenIdAndActiveTrue(show.getScreen().getId()).stream().map(seatEntity::getId).toList();
        CyclicBarrier start = new CyclicBarrier(ids.size() + 1);
        ExecutorService people = Executors.newFixedThreadPool(ids.size() + 1);
        try {
            List<Callable<Object>> tasks = new java.util.ArrayList<>(ids.stream().map(id -> (Callable<Object>) () -> {
                String person = newUserFast();
                start.await();
                return pay(person, book(person, show.getId(), id));
            }).toList());
            tasks.add(() -> {
                start.await();
                Thread.sleep(15);
                return bookingService.cancelShow(show.getId());
            });
            List<Future<Object>> results = people.invokeAll(tasks);
            results.get(ids.size()).get();
        } finally {
            people.shutdownNow();
        }
        refunds.refundPending();

        assertThat(inventory.findByShowId(show.getId())).allMatch(row -> row.getStatus() == seatInventoryStatusEnum.AVAILABLE);
        for (bookingEntity booking : bookings.findAll()) {
            if (!booking.getShow().getId().equals(show.getId())) continue;
            assertThat(booking.getBookingStatus()).isEqualTo(bookingStatusEnum.CANCELLED);
            payments.findByBookingId(booking.getId()).ifPresent(payment ->
                    assertThat(payment.getPaymentStatus()).isIn(paymentStatusEnum.REFUNDED, paymentStatusEnum.PENDING, paymentStatusEnum.FAILED));
            assertThat(payments.findByBookingId(booking.getId()).filter(p -> p.getTransactionReference() != null)
                    .filter(p -> p.getPaymentStatus() != paymentStatusEnum.REFUNDED)).as("money that was not given back").isEmpty();
        }
    }

    @Test
    void theReportAddsUpWhatWasPaid() throws Exception {
        LocalDate today = LocalDate.now(), showDay = show.getShowStartTime().toLocalDate();
        SalesReport before = sales.report(today, today);
        String alice = newUserFast();
        List<Long> ids = seats.findByScreenIdAndActiveTrue(show.getScreen().getId()).stream().map(seatEntity::getId).toList();
        pay(alice, book(alice, show.getId(), ids.get(0)));
        pay(alice, book(alice, show.getId(), ids.get(1)));
        Long returned = book(alice, show.getId(), ids.get(2));
        pay(alice, returned);
        bookingService.cancelBooking(alice, returned);
        book(alice, show.getId(), ids.get(3)); // not paid

        SalesReport after = sales.report(today, today);
        BigDecimal price = new BigDecimal("200.00"); // Recliner seats cost twice the base price of 100
        assertThat(after.bookings() - before.bookings()).isEqualTo(2);
        assertThat(after.seats() - before.seats()).isEqualTo(2);
        assertThat(after.revenue().subtract(before.revenue())).isEqualByComparingTo(price.multiply(new BigDecimal(2)));
        assertThat(after.refunded().subtract(before.refunded())).isEqualByComparingTo(price);
        assertThat(after.days()).singleElement().satisfies(d -> assertThat(d.day()).isEqualTo(today));
        assertThat(after.movies()).anySatisfy(m -> {
            assertThat(m.movieId()).isEqualTo(show.getMovie().getId());
            assertThat(m.revenue()).isEqualByComparingTo("400");
        });

        SalesReport seatsThatDay = sales.report(showDay, showDay);
        assertThat(seatsThatDay.fullestShows()).anySatisfy(s -> {
            assertThat(s.showId()).isEqualTo(show.getId());
            assertThat(s.sold()).isEqualTo(2);
            assertThat(s.seats()).isEqualTo(6);
        });
        assertThat(seatsThatDay.seatsInShows()).isGreaterThanOrEqualTo(6);

        asAdmin("GET", "/admin/sales?from=" + today + "&to=" + today, null).andExpect(jsonPath("$.days[0].day").value(today.toString()));
        asAdmin("GET", "/admin/sales?from=" + today + "&to=" + today.minusDays(1), null).andExpect(status().isBadRequest());
        asAdmin("GET", "/admin/sales?from=2020-01-01&to=" + today, null).andExpect(status().isBadRequest());
        asAdmin("GET", "/admin/sales?from=yesterday&to=" + today, null).andExpect(status().isBadRequest());
    }

    private ResultActions asAdmin(String method, String path, Object body) throws Exception {
        var request = request(HttpMethod.valueOf(method), path).with(user("admin@example.com").roles("ADMIN"));
        if (body != null) request.contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        return mvc.perform(request);
    }

    private static movieCreateRequestDto movie(showEntity show) {
        movieCreateRequestDto movie = new movieCreateRequestDto();
        movie.setTitle("Any");
        movie.setDurationMinutes(100);
        movie.setLanguage("Hindi");
        movie.setGenre("Action");
        return movie;
    }

    private static showCreateRequestDto showRequest(showEntity show, LocalDateTime start) {
        showCreateRequestDto dto = new showCreateRequestDto();
        dto.setMovieId(show.getMovie().getId());
        dto.setScreenId(show.getScreen().getId());
        dto.setShowStartTime(start);
        dto.setShowEndTime(start.plusHours(2));
        dto.setBasePrice(new BigDecimal("100.00"));
        return dto;
    }
}
