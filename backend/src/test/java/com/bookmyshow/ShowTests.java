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
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Creating shows and closing them for booking (plan steps 1.3, 1.8 and 5.10). */
class ShowTests extends IntegrationTest {

    private static final ZoneId INDIA = ZoneId.of("Asia/Kolkata");

    @Test
    void aNewShowCanBeBookedFromStartToFinish() {
        showCreateRequestDto dto = request(newScreen(), LocalDateTime.now(INDIA).plusDays(2));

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

    @Test
    void aShowInThePastIsRefused() {
        assertThatThrownBy(() -> showService.create(request(newScreen(), LocalDateTime.now(INDIA).minusMinutes(5))))
                .hasMessageContaining("in the future");
    }

    @Test
    void twoShowsCannotShareAScreenAtTheSameTime() {
        Long screen = newScreen();
        LocalDateTime start = LocalDateTime.now(INDIA).plusDays(2).truncatedTo(ChronoUnit.MINUTES);
        showService.create(request(screen, start));

        assertThatThrownBy(() -> showService.create(request(screen, start.plusHours(1)))).hasMessageContaining("Another show");
        assertThatThrownBy(() -> showService.create(request(screen, start.minusHours(1)))).hasMessageContaining("Another show");
        showService.create(request(screen, start.plusHours(2))); // right after it
        showService.create(request(newScreen(), start));
    }

    @Test
    void oneRequestListsTheShowsOfEveryMovie() throws Exception {
        Long first = newShow(LocalDateTime.now(INDIA).plusHours(5)).getId();
        Long second = newShow(LocalDateTime.now(INDIA).plusHours(4)).getId();
        assertThat(showService.getUpcoming()).extracting(showResponseDto::getId).containsSubsequence(second, first);
        mvc.perform(get("/shows")).andExpect(status().isOk()).andExpect(jsonPath("$[0].movieTitle").isNotEmpty());
    }

    private showCreateRequestDto request(Long screenId, LocalDateTime start) {
        showCreateRequestDto dto = new showCreateRequestDto();
        dto.setMovieId(newMovie());
        dto.setScreenId(screenId);
        dto.setShowStartTime(start);
        dto.setShowEndTime(start.plusHours(2));
        dto.setBasePrice(new BigDecimal("100.00"));
        return dto;
    }
}
