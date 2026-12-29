package com.bookmyshow;

import com.bookmyshow.dto.bookingRequestDto;
import com.bookmyshow.entity.bookingEntity;
import com.bookmyshow.entity.seatEntity;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.LongStream;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Nobody can hold a whole theatre (plan step 2.7). Each test show has 6 seats. */
class SeatLimitTests extends IntegrationTest {

    private String alice;
    private showEntity first;
    private showEntity second;

    @BeforeEach
    void setUp() {
        alice = newUser();
        first = newShow(LocalDateTime.now().plusDays(2));
        second = newShow(LocalDateTime.now().plusDays(3));
    }

    @Test
    void oneBookingTakesTenSeatsAtMost() {
        List<Long> eleven = LongStream.rangeClosed(1, 11).boxed().toList();
        assertThatThrownBy(() -> bookSeats(alice, first, eleven)).hasMessageContaining("up to 10 seats");
    }

    @Test
    void severalUnpaidBookingsTogetherHoldTenSeatsAtMost() {
        Long six = bookSeats(alice, first, seatsOf(first));
        bookSeats(alice, second, seatsOf(second).subList(0, 4));
        List<Long> oneMore = List.of(seatsOf(second).get(4));

        assertThatThrownBy(() -> bookSeats(alice, second, oneMore)).hasMessageContaining("not paid for");
        bookSeats(newUser(), second, oneMore); // other people are not affected
        bookingService.cancelBooking(alice, six);
        bookSeats(alice, second, List.of(seatsOf(second).get(5)));
    }

    @Test
    void paidAndExpiredSeatsDoNotCount() {
        pay(alice, bookSeats(alice, first, seatsOf(first)));
        bookingEntity old = bookings.findById(bookSeats(alice, second, seatsOf(second).subList(0, 5))).orElseThrow();
        old.setBookedAt(LocalDateTime.now().minusMinutes(11));
        bookings.save(old);
        showEntity third = newShow(LocalDateTime.now().plusDays(4));
        bookSeats(alice, third, seatsOf(third));
    }

    private List<Long> seatsOf(showEntity show) {
        return seats.findByScreenIdAndActiveTrue(show.getScreen().getId()).stream().map(seatEntity::getId).toList();
    }

    private Long bookSeats(String email, showEntity show, List<Long> seatIds) {
        bookingRequestDto dto = new bookingRequestDto();
        dto.setShowId(show.getId());
        dto.setSeatIds(seatIds);
        return bookingService.initiateBooking(email, dto).getId();
    }
}
