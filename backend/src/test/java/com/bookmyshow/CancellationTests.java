package com.bookmyshow;

import com.bookmyshow.entity.*;
import com.bookmyshow.support.IntegrationTest;
import com.bookmyshow.util.IndiaTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Refunds, the cancellation deadline and bookings nobody paid for (plan steps 5.5 and 6.2). */
class CancellationTests extends IntegrationTest {

    private String alice;

    @BeforeEach
    void setUp() {
        alice = newUser();
    }

    @Test
    void aPaidBookingIsRefunded() throws Exception {
        Long booking = bookFor(IndiaTime.now().plusHours(3));
        pay(alice, booking);
        mvc.perform(delete("/bookings/" + booking + "/cancel").with(user(alice)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookingStatus").value("CANCELLED"))
                .andExpect(jsonPath("$.paymentStatus").value("REFUNDED"));
        mvc.perform(get("/bookings").with(user(alice)))
                .andExpect(jsonPath("$[0].paymentStatus").value("REFUNDED"));
    }

    @Test
    void aPaidBookingCannotBeCancelledShortlyBeforeTheShow() throws Exception {
        Long booking = bookFor(IndiaTime.now().plusHours(1));
        pay(alice, booking);
        mvc.perform(delete("/bookings/" + booking + "/cancel").with(user(alice))).andExpect(status().isConflict());
        assertThat(statusOf(booking)).isEqualTo(bookingStatusEnum.CONFIRMED);
    }

    @Test
    void anUnpaidBookingCanBeCancelledUntilTheShow() throws Exception {
        Long booking = bookFor(IndiaTime.now().plusHours(1));
        mvc.perform(delete("/bookings/" + booking + "/cancel").with(user(alice)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").isEmpty());
    }

    @Test
    void aBookingNobodyPaidForIsClosed() {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        Long old = book(alice, show.getId(), firstSeat(show));
        Long recent = bookFor(LocalDateTime.now().plusDays(3));
        Long paid = bookFor(LocalDateTime.now().plusDays(4));
        pay(alice, paid);
        makeOld(old);
        makeOld(paid);
        cleanupService.releaseExpiredLocks();
        assertThat(statusOf(old)).as("still holds its seat").isEqualTo(bookingStatusEnum.INITIATED);

        expireHold(show, firstSeat(show));
        cleanupService.releaseExpiredLocks();

        assertThat(statusOf(old)).isEqualTo(bookingStatusEnum.EXPIRED);
        assertThat(statusOf(recent)).isEqualTo(bookingStatusEnum.INITIATED);
        assertThat(statusOf(paid)).isEqualTo(bookingStatusEnum.CONFIRMED);
    }

    @Test
    void theTimeLeftToPayIsShownUntilItRunsOut() {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        Long booking = book(alice, show.getId(), firstSeat(show));
        assertThat(bookingService.getBookingById(alice, booking).getSecondsToPay()).isBetween(590L, 600L);
        assertThat(bookingService.getUserBookings(alice, 0, 50).get(0).getSecondsToPay()).isBetween(590L, 600L);

        expireHold(show, firstSeat(show));
        assertThat(bookingService.getBookingById(alice, booking).getSecondsToPay()).isNull();

        Long paid = bookFor(LocalDateTime.now().plusDays(3));
        pay(alice, paid);
        assertThat(bookingService.getBookingById(alice, paid).getSecondsToPay()).isNull();
    }

    private Long bookFor(LocalDateTime start) {
        showEntity show = newShow(start);
        return book(alice, show.getId(), firstSeat(show));
    }

    private void makeOld(Long id) {
        bookingEntity booking = bookings.findById(id).orElseThrow();
        booking.setBookedAt(LocalDateTime.now().minusMinutes(11));
        bookings.save(booking);
    }
}
