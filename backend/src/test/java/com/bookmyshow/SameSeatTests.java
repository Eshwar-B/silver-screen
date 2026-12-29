package com.bookmyshow;

import com.bookmyshow.entity.seatInventoryStatusEnum;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.exception.SeatAlreadyBookedException;
import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/** Plan step 4.1: many people, one seat, the same moment. */
class SameSeatTests extends IntegrationTest {

    private static final int PEOPLE = 100;

    @Test
    void exactlyOneOfAHundredPeopleGetsTheSeat() throws Exception {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        Long seat = firstSeat(show);
        List<String> people = IntStream.range(0, PEOPLE).mapToObj(i -> newUserFast()).toList();
        CountDownLatch go = new CountDownLatch(1);
        ExecutorService threads = Executors.newFixedThreadPool(PEOPLE);
        try {
            List<Future<Object>> tries = people.stream().map(person -> threads.submit(() -> {
                go.await();
                try {
                    return (Object) book(person, show.getId(), seat);
                } catch (Exception refused) {
                    return refused;
                }
            })).toList();
            go.countDown();

            int booked = 0;
            for (Future<Object> one : tries) {
                Object result = one.get(60, TimeUnit.SECONDS);
                if (result instanceof Long) booked++;
                // The retry reads the seat again, so everyone else is told that it is taken
                else assertThat(result).isInstanceOf(SeatAlreadyBookedException.class);
            }
            assertThat(booked).isEqualTo(1);
        } finally {
            threads.shutdownNow();
        }
        assertThat(seatRow(show, seat).getStatus()).isEqualTo(seatInventoryStatusEnum.LOCKED);
    }
}
