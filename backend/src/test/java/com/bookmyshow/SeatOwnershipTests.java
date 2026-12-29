package com.bookmyshow;

import com.bookmyshow.entity.bookingStatusEnum;
import com.bookmyshow.entity.seatInventoryStatusEnum;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.exception.SeatAlreadyBookedException;
import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** A seat belongs to the booking that holds it (plan steps 1.1 and 1.2). */
class SeatOwnershipTests extends IntegrationTest {

    private String alice;
    private String bob;
    private showEntity show;
    private Long seat;

    @BeforeEach
    void setUp() {
        alice = newUser();
        bob = newUser();
        show = newShow(LocalDateTime.now().plusDays(2));
        seat = firstSeat(show);
    }

    @Test
    void payingInTimeBooksTheSeat() {
        Long booking = book(alice, show.getId(), seat);
        pay(alice, booking);

        assertThat(statusOf(booking)).isEqualTo(bookingStatusEnum.CONFIRMED);
        assertThat(seatRow(show, seat).getStatus()).isEqualTo(seatInventoryStatusEnum.BOOKED);
    }

    @Test
    void latePaymentCannotTakeASeatSomeoneElseBought() {
        Long late = book(alice, show.getId(), seat);
        expireHold(show, seat);
        Long paid = book(bob, show.getId(), seat);
        pay(bob, paid);

        assertThatThrownBy(() -> pay(alice, late)).hasMessageContaining("expired");
        assertThat(statusOf(late)).isNotEqualTo(bookingStatusEnum.CONFIRMED);
        assertThat(statusOf(paid)).isEqualTo(bookingStatusEnum.CONFIRMED);
    }

    @Test
    void latePaymentCannotTakeASeatSomeoneElseIsHolding() {
        Long late = book(alice, show.getId(), seat);
        expireHold(show, seat);
        Long holding = book(bob, show.getId(), seat);

        assertThatThrownBy(() -> pay(alice, late)).hasMessageContaining("expired");
        pay(bob, holding);
        assertThat(statusOf(holding)).isEqualTo(bookingStatusEnum.CONFIRMED);
    }

    @Test
    void latePaymentIsRefusedEvenIfNobodyElseWantsTheSeat() {
        Long late = book(alice, show.getId(), seat);
        expireHold(show, seat);
        cleanupService.releaseExpiredLocks();

        assertThatThrownBy(() -> pay(alice, late)).hasMessageContaining("expired");
        assertThat(seatRow(show, seat).getStatus()).isEqualTo(seatInventoryStatusEnum.AVAILABLE);
    }

    @Test
    void cancellingAnOldBookingLeavesSomeoneElsesSeatAlone() {
        Long old = book(alice, show.getId(), seat);
        expireHold(show, seat);
        cleanupService.releaseExpiredLocks();
        pay(bob, book(bob, show.getId(), seat));

        bookingService.cancelBooking(alice, old);

        assertThat(seatRow(show, seat).getStatus()).isEqualTo(seatInventoryStatusEnum.BOOKED);
        assertThatThrownBy(() -> book(newUser(), show.getId(), seat))
                .isInstanceOf(SeatAlreadyBookedException.class);
    }

    @Test
    void cancellingYourOwnBookingFreesTheSeat() {
        Long booking = book(alice, show.getId(), seat);
        pay(alice, booking);

        bookingService.cancelBooking(alice, booking);

        assertThat(seatRow(show, seat).getStatus()).isEqualTo(seatInventoryStatusEnum.AVAILABLE);
        pay(bob, book(bob, show.getId(), seat));
    }
}
