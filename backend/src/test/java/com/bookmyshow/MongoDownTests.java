package com.bookmyshow;

import com.bookmyshow.dto.movieResponseDto;
import com.bookmyshow.entity.bookingStatusEnum;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

import java.time.Duration;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTimeout;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** The main rule: when MongoDB is set up but does not answer, people can still find movies and book. */
@TestPropertySource(properties = "app.mongodb.uri=mongodb://127.0.0.1:1/tests?serverSelectionTimeoutMS=500")
class MongoDownTests extends IntegrationTest {

    @Test
    void bookingAndMoviesStillWork() throws Exception {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        String email = newUser();
        Long booking = book(email, show.getId(), firstSeat(show));
        pay(email, booking);
        assertThat(statusOf(booking)).isEqualTo(bookingStatusEnum.CONFIRMED);

        Long movie = show.getMovie().getId();
        mvc.perform(get("/movies/" + movie)).andExpect(status().isOk()).andExpect(jsonPath("$.details").isEmpty());
        assertThat(movieService.searchMovies("test mov", null, null, null, null))
                .extracting(movieResponseDto::getId).contains(movie);
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());

        mvc.perform(get("/bookings/" + booking + "/history").with(user(email)))
                .andExpect(status().isServiceUnavailable()).andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void afterRepeatedFailuresPagesDoNotWaitForMongoDB() {
        Long movie = newMovie();
        for (int i = 0; i < 3; i++) movieService.getById(movie);
        assertTimeout(Duration.ofMillis(400), () -> { for (int i = 0; i < 20; i++) movieService.getById(movie); });
    }
}
