package com.bookmyshow;

import com.bookmyshow.dto.showResponseDto;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.entity.showStatusEnum;
import com.bookmyshow.service.DemoShowService;
import com.bookmyshow.support.IntegrationTest;
import com.bookmyshow.util.IndiaTime;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** A demo site stays full: shows that are over are planned again within the next three days. */
class DemoShowTests extends IntegrationTest {

    @Autowired DemoShowService demoShows;

    @Test
    void aShowNobodyBookedMovesToTheSameTimeOnALaterDay() {
        showEntity show = newShow(IndiaTime.now().plusDays(1));
        LocalDateTime start = moveBack(show, 10);

        demoShows.renew();

        showEntity after = shows.findById(show.getId()).orElseThrow();
        assertThat(after.getShowStartTime()).isBetween(IndiaTime.now(), IndiaTime.now().plusDays(3));
        assertThat(after.getShowStartTime().toLocalTime()).isEqualTo(start.toLocalTime());
        assertThat(Duration.between(after.getShowStartTime(), after.getShowEndTime())).isEqualTo(lengthOf(show));
        book(newUser(), show.getId(), firstSeat(show));
    }

    @Test
    void aBookedShowKeepsItsDateAndGetsACopy() {
        showEntity show = newShow(IndiaTime.now().plusDays(1));
        String email = newUser();
        Long booking = book(email, show.getId(), firstSeat(show));
        pay(email, booking);
        LocalDateTime start = moveBack(show, 1);

        demoShows.renew();
        demoShows.renew(); // the second time must not add another copy

        showEntity old = shows.findById(show.getId()).orElseThrow();
        assertThat(old.getShowStartTime()).isEqualTo(start);
        assertThat(old.getStatus()).isEqualTo(showStatusEnum.COMPLETED);
        List<showResponseDto> upcoming = showService.getUpcomingByMovie(show.getMovie().getId());
        assertThat(upcoming).hasSize(1);
        showEntity copy = shows.findById(upcoming.get(0).getId()).orElseThrow();
        book(newUser(), copy.getId(), firstSeat(copy)); // all its seats are free
    }

    @Test
    void upcomingAndRunningShowsStayAsTheyAre() {
        showEntity upcoming = newShow(IndiaTime.now().plusDays(2));
        showEntity running = newShow(IndiaTime.now().plusDays(1));
        running.setShowStartTime(IndiaTime.now().minusMinutes(30));
        running.setShowEndTime(IndiaTime.now().plusHours(2));
        shows.save(running);
        LocalDateTime upcomingStart = shows.findById(upcoming.getId()).orElseThrow().getShowStartTime();
        LocalDateTime runningStart = shows.findById(running.getId()).orElseThrow().getShowStartTime();

        demoShows.renew();

        assertThat(shows.findById(upcoming.getId()).orElseThrow().getShowStartTime()).isEqualTo(upcomingStart);
        assertThat(shows.findById(running.getId()).orElseThrow().getShowStartTime()).isEqualTo(runningStart);
    }

    @Test
    void nothingMovesUnlessTheSettingIsOn() {
        showEntity show = newShow(IndiaTime.now().plusDays(1));
        LocalDateTime start = moveBack(show, 5);
        demoShows.renewOnDemoSites();
        assertThat(shows.findById(show.getId()).orElseThrow().getShowStartTime()).isEqualTo(start);
    }

    /** Moves the show into the past and returns its stored start time. */
    private LocalDateTime moveBack(showEntity show, int days) {
        Duration length = lengthOf(show);
        show.setShowStartTime(show.getShowStartTime().minusDays(1 + days));
        show.setShowEndTime(show.getShowStartTime().plus(length));
        shows.save(show);
        return shows.findById(show.getId()).orElseThrow().getShowStartTime();
    }

    private static Duration lengthOf(showEntity show) {
        return Duration.between(show.getShowStartTime(), show.getShowEndTime());
    }
}
