package com.bookmyshow;

import com.bookmyshow.dto.seatAvailabilityDto;
import com.bookmyshow.entity.seatInventoryStatusEnum;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.support.IntegrationTest;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Lists read the database a fixed number of times, however long they are (plan steps 5.8 and 5.9). */
class QueryCountTests extends IntegrationTest {

    @Autowired private EntityManagerFactory entityManagers;
    private Statistics statistics;

    @BeforeEach
    void count() {
        statistics = entityManagers.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
    }

    @AfterEach
    void stopCounting() {
        statistics.setStatisticsEnabled(false);
    }

    @Test
    void theSeatMapTakesTwoQueriesAndIsNeverOld() {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        Long seat = firstSeat(show);
        assertThat(statusOnMap(show, seat)).isEqualTo(seatInventoryStatusEnum.AVAILABLE);

        book(newUserFast(), show.getId(), seat);
        statistics.clear();

        assertThat(statusOnMap(show, seat)).isEqualTo(seatInventoryStatusEnum.LOCKED);
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(2);
    }

    @Test
    void myBookingsTakeTheSameQueriesForOneAsForFive() {
        String alice = newUserFast();
        bookAnother(alice);
        long forOne = queriesForMyBookings(alice, 1);
        for (int i = 0; i < 4; i++) bookAnother(alice);
        assertThat(queriesForMyBookings(alice, 5)).isEqualTo(forOne).isLessThanOrEqualTo(5);
        assertThat(bookingService.getUserBookings(alice, 1, 3)).hasSize(2);
    }

    private long queriesForMyBookings(String email, int expected) {
        statistics.clear();
        assertThat(bookingService.getUserBookings(email, 0, 50)).hasSize(expected)
                .allSatisfy(booking -> assertThat(booking.getSeats()).hasSize(1));
        return statistics.getPrepareStatementCount();
    }

    private void bookAnother(String email) {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        book(email, show.getId(), firstSeat(show));
    }

    private seatInventoryStatusEnum statusOnMap(showEntity show, Long seat) {
        return screenService.getSeatAvailability(show.getId(), show.getScreen().getId()).stream()
                .filter(s -> s.getSeatId().equals(seat)).map(seatAvailabilityDto::getStatus).findFirst().orElseThrow();
    }
}
