package com.bookmyshow;

import com.bookmyshow.entity.showEntity;
import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A mistake in the request is answered with 4xx and a message, never with 500 (plan step 5.1). */
class ErrorCodeTests extends IntegrationTest {

    @Test
    void unreadableJson() throws Exception {
        answers(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content("{not json"), 400);
    }

    @Test
    void unknownPaymentMethod() throws Exception {
        answers(post("/payments").with(user("a@example.com")).contentType(MediaType.APPLICATION_JSON)
                .content("{\"bookingId\":1,\"paymentMethod\":\"GOLD\"}"), 400);
    }

    @Test
    void missingParameter() throws Exception {
        answers(get("/theatres"), 400);
    }

    @Test
    void textWhereANumberBelongs() throws Exception {
        answers(get("/movies/abc"), 400);
    }

    @Test
    void unknownAddress() throws Exception {
        answers(get("/movies/1/nothing-here"), 404);
    }

    @Test
    void methodThatIsNotAllowed() throws Exception {
        answers(put("/bookings").with(user("a@example.com")), 405);
    }

    @Test
    void wrongContentType() throws Exception {
        answers(post("/auth/login").contentType(MediaType.TEXT_PLAIN).content("hello"), 415);
    }

    @Test
    void cancellingTwice() throws Exception {
        String owner = newUser();
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        Long booking = book(owner, show.getId(), firstSeat(show));
        mvc.perform(delete("/bookings/" + booking + "/cancel").with(user(owner))).andExpect(status().isOk());
        answers(delete("/bookings/" + booking + "/cancel").with(user(owner)), 409);
    }

    @Test
    void seatThatIsTaken() throws Exception {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        book(newUser(), show.getId(), firstSeat(show));
        answers(post("/bookings").with(user(newUser())).contentType(MediaType.APPLICATION_JSON)
                .content("{\"showId\":" + show.getId() + ",\"seatIds\":[" + firstSeat(show) + "]}"), 409);
    }

    private ResultActions answers(MockHttpServletRequestBuilder request, int code) throws Exception {
        return mvc.perform(request).andExpect(status().is(code)).andExpect(jsonPath("$.message").isNotEmpty());
    }
}
