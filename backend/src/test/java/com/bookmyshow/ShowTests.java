package com.bookmyshow;

import com.bookmyshow.dto.showCreateRequestDto;
import com.bookmyshow.dto.showResponseDto;
import com.bookmyshow.entity.bookingStatusEnum;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Creating shows and closing them for booking (plan steps 1.3 and 1.8). */
class ShowTests extends IntegrationTest {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    @Test
    void aNewShowCanBeBookedFromStartToFinish() {
        showCreateRequestDto dto = new showCreateRequestDto();
        dto.setMovieId(newMovie());
        dto.setScreenId(newScreen());
        dto.setShowStartTime(LocalDateTime.now().plusDays(2));
        dto.setShowEndTime(LocalDateTime.now().plusDays(2).plusHours(2));
        dto.setBasePrice(new BigDecimal("100.00"));

        showResponseDto show = showService.create(dto);
        Long seat = seats.findByScreenIdAndActiveTrue(dto.getScreenId()).get(0).getId();
        String user = newUser();
        Long booking = book(user, show.getId(), seat);
        pay(user, booking);

        assertThat(statusOf(booking)).isEqualTo(bookingStatusEnum.CONFIRMED);
    }

    @Test
    void aShowThatStartedAnHourAgoInIndiaIsNotListed() {
        showEntity show = newShow(LocalDateTime.now(INDIA).minusHours(1));
        assertThat(showService.getUpcomingByMovie(show.getMovie().getId())).isEmpty();
    }

    @Test
    void aShowThatStartsInAnHourInIndiaIsListed() {
        showEntity show = newShow(LocalDateTime.now(INDIA).plusHours(1));
        assertThat(showService.getUpcomingByMovie(show.getMovie().getId())).hasSize(1);
    }

    @Test
    void aShowThatHasStartedCannotBeBooked() {
        showEntity show = newShow(LocalDateTime.now(INDIA).minusHours(1));
        assertThatThrownBy(() -> book(newUser(), show.getId(), firstSeat(show)))
                .hasMessageContaining("already started");
    }
}
