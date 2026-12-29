package com.bookmyshow;

import com.bookmyshow.entity.showEntity;
import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The account box in the menu bar. */
class UserProfileTests extends IntegrationTest {

    @Test
    void showsTheUsersOwnDetailsAndCountsOnlyPaidBookings() throws Exception {
        String email = newUser();
        showEntity show = newShow(LocalDateTime.now().plusDays(1));
        Long[] seatIds = seats.findByScreenIdAndActiveTrue(show.getScreen().getId()).stream()
                .map(seat -> seat.getId()).toArray(Long[]::new);
        pay(email, book(email, show.getId(), seatIds[0]));
        book(email, show.getId(), seatIds[1]); // never paid
        String someoneElse = newUser();
        pay(someoneElse, book(someoneElse, show.getId(), seatIds[2]));

        mvc.perform(get("/users/me").with(user(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test User"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.memberSince").isNotEmpty())
                .andExpect(jsonPath("$.confirmedBookings").value(1))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void needsALogin() throws Exception {
        mvc.perform(get("/users/me")).andExpect(status().isUnauthorized());
    }
}
