package com.bookmyshow;

import com.bookmyshow.entity.showEntity;
import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.time.LocalDateTime;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A payment is visible only to the person who made the booking. */
class PaymentAccessTests extends IntegrationTest {

    private String owner;
    private String stranger;
    private Long bookingId;

    @BeforeEach
    void ownerHoldsASeat() {
        owner = newUser();
        stranger = newUser();
        showEntity show = newShow(LocalDateTime.now().plusDays(1));
        bookingId = book(owner, show.getId(), firstSeat(show));
    }

    @Test
    void theOwnerSeesTheirPayment() throws Exception {
        pay(owner, bookingId);
        mvc.perform(get("/payments/booking/" + bookingId).with(user(owner)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingId").value(bookingId))
                .andExpect(jsonPath("$.paymentStatus").value("SUCCESS"));
    }

    @Test
    void anotherUserCannotSeeThePayment() throws Exception {
        pay(owner, bookingId);
        mvc.perform(get("/payments/booking/" + bookingId).with(user(stranger)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.transactionReference").doesNotExist());
    }

    @Test
    void anotherUserCannotTellWhetherABookingIsPaid() throws Exception {
        mvc.perform(get("/payments/booking/" + bookingId).with(user(stranger)))
                .andExpect(status().isForbidden());
    }

    @Test
    void anotherUserCannotPayForTheBooking() throws Exception {
        mvc.perform(post("/payments").with(user(stranger)).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bookingId\":" + bookingId + ",\"paymentMethod\":\"UPI\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void theOwnerGetsNotFoundBeforePaying() throws Exception {
        mvc.perform(get("/payments/booking/" + bookingId).with(user(owner)))
                .andExpect(status().isNotFound());
    }

    @Test
    void needsALogin() throws Exception {
        mvc.perform(get("/payments/booking/" + bookingId)).andExpect(status().isUnauthorized());
    }
}
