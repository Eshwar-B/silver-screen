package com.bookmyshow;

import com.bookmyshow.dto.MovieDetails;
import com.bookmyshow.dto.movieCreateRequestDto;
import com.bookmyshow.dto.movieResponseDto;
import com.bookmyshow.entity.movieEntity;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.mongo.MovieDetailsLoader;
import com.bookmyshow.mongo.MovieDetailsStore;
import com.bookmyshow.support.IntegrationTest;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import org.bson.Document;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Movie details, search and booking history with a stand-in for MongoDB.
 * The stand-in has no Atlas Search, so near spellings are not covered here.
 */
class MongoTests extends IntegrationTest {

    private static final MongoServer SERVER = new MongoServer(new MemoryBackend());
    private static final String URI = "mongodb:/" + SERVER.bind() + "/tests";

    @DynamicPropertySource
    static void useTheStandIn(DynamicPropertyRegistry settings) {
        settings.add("app.mongodb.uri", () -> URI);
    }

    @AfterAll
    static void stop() {
        SERVER.shutdownNow();
    }

    @Autowired MovieDetailsLoader loader;
    @Autowired MovieDetailsStore details;

    @Test
    void aNewMovieIsFoundByItsCastAndDirector() throws Exception {
        Long id = create("Night Bus", "Tamil", new MovieDetails(List.of("Meera Rao"), List.of("Arjun Das", "Lena Paul"), null));

        mvc.perform(get("/movies/" + id)).andExpect(status().isOk())
                .andExpect(jsonPath("$.details.directors[0]").value("Meera Rao"))
                .andExpect(jsonPath("$.details.cast[1]").value("Lena Paul"))
                .andExpect(jsonPath("$.details.music").isEmpty());

        assertThat(search("night", null)).containsExactly(id);
        assertThat(search("lena paul", null)).containsExactly(id);
        assertThat(search("MEERA", null)).containsExactly(id);
        assertThat(search("lena paul", "Hindi")).isEmpty();
        assertThat(search("nobody at all", null)).isEmpty();
        assertThat(search(".*", null)).isEmpty();
    }

    @Test
    void aMatchingTitleComesBeforeAMatchingActor() {
        Long byActor = create("Second Film", "Tamil", new MovieDetails(null, List.of("Quartz Kumar"), null));
        Long byTitle = create("Quartz", "Tamil", null);
        assertThat(search("quartz", null)).containsExactly(byTitle, byActor);
    }

    @Test
    void knownMoviesGetTheirDetailsOnceAndKeepLaterChanges() throws Exception {
        movieEntity movie = movies.findById(newMovie()).orElseThrow();
        movie.setTitle("Oppenheimer");
        Long known = movies.save(copyOf(movie)).getId(); // straight into MySQL, as in the demo data

        loader.load();
        assertThat(details.find(known).orElseThrow().directors()).containsExactly("Christopher Nolan");

        details.save(known, "Oppenheimer", new MovieDetails(List.of("Changed"), null, null));
        loader.load();
        assertThat(details.find(known).orElseThrow().directors()).containsExactly("Changed");
    }

    @Test
    void theHistoryShowsEveryStepOfABooking() throws Exception {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        String email = newUser();
        Long booking = book(email, show.getId(), firstSeat(show));
        mvc.perform(get("/bookings/" + booking + "/history").with(user(email))).andExpect(status().isOk())
                .andExpect(jsonPath("$.bookedAt").isNotEmpty())
                .andExpect(jsonPath("$.paidAt").isEmpty());

        pay(email, booking);
        bookingService.cancelBooking(email, booking);
        mvc.perform(get("/bookings/" + booking + "/history").with(user(email)))
                .andExpect(jsonPath("$.paymentMethod").value("UPI"))
                .andExpect(jsonPath("$.cancelledAt").isNotEmpty());

        LocalDateTime paidAt = paymentService.getPaymentByBookingId(email, booking).getPaidAt();
        try (MongoClient client = MongoClients.create(URI)) {
            Document saved = client.getDatabase("tests").getCollection("booking_history").find(new Document("_id", booking)).first();
            assertThat(saved.getDate("paidAt").toInstant().atOffset(java.time.ZoneOffset.UTC).toLocalDateTime())
                    .isEqualToIgnoringNanos(paidAt);
            assertThat(saved.toJson()).doesNotContain(email).doesNotContain("Test User");
        }
    }

    @Test
    void theHistoryIsPrivate() throws Exception {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        Long booking = book(newUser(), show.getId(), firstSeat(show));
        mvc.perform(get("/bookings/" + booking + "/history").with(user(newUser()))).andExpect(status().isForbidden());
        mvc.perform(get("/bookings/" + booking + "/history")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void namesThatAreTooLongAreRefused() throws Exception {
        String movie = """
                {"title":"Long","durationMinutes":90,"language":"Hindi","genre":"Drama","details":{"cast":["%s"]}}""";
        mvc.perform(post("/movies").contentType("application/json").content(movie.formatted("x".repeat(101))))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/movies").contentType("application/json").content(movie.formatted("Fine Name")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.details.cast[0]").value("Fine Name"));
    }

    private Long create(String title, String language, MovieDetails people) {
        movieCreateRequestDto dto = new movieCreateRequestDto();
        dto.setTitle(title);
        dto.setDurationMinutes(120);
        dto.setLanguage(language);
        dto.setGenre("Drama");
        dto.setDetails(people);
        return movieService.create(dto).getId();
    }

    private List<Long> search(String text, String language) {
        return movieService.searchMovies(text, language, null, null, null).stream().map(movieResponseDto::getId).toList();
    }

    private static movieEntity copyOf(movieEntity movie) {
        movieEntity copy = new movieEntity();
        copy.setTitle(movie.getTitle());
        copy.setDurationMinutes(movie.getDurationMinutes());
        copy.setLanguage(movie.getLanguage());
        copy.setGenre(movie.getGenre());
        return copy;
    }
}
