package com.bookmyshow;

import com.bookmyshow.entity.showEntity;
import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.support.IntegrationTest;
import com.bookmyshow.util.Masked;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.context.event.ApplicationEventMulticaster;
import org.springframework.transaction.event.TransactionalApplicationListener;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** What free hosting relies on: no Kafka or Redis, a public health check, and nothing else public. */
@ExtendWith(OutputCaptureExtension.class)
class HostingTests extends IntegrationTest {

    @Autowired TransactionTemplate transaction;
    @Autowired ApplicationEventMulticaster events;

    @Test
    void eventsArriveWithoutKafka(CapturedOutput log) {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        String email = newUser();
        Long booking = book(email, show.getId(), firstSeat(show));
        pay(email, booking);
        bookingService.cancelBooking(email, booking);

        String reference = bookings.findById(booking).orElseThrow().getBookingReference();
        assertThat(log).containsOnlyOnce("[AUDIT] BOOKING_CREATED | ref=" + reference)
                .containsOnlyOnce("[AUDIT] PAYMENT_COMPLETED | ref=" + reference)
                .containsOnlyOnce("[AUDIT] BOOKING_CANCELLED | ref=" + reference)
                .contains("[NOTIFICATION] Payment completed - sending ticket to " + Masked.email(email))
                .doesNotContain(email);
    }

    @Test
    void aBookingThatIsNotSavedSendsNoEvent(CapturedOutput log) {
        showEntity show = newShow(LocalDateTime.now().plusDays(2));
        String email = newUser();
        Long seat = firstSeat(show);
        transaction.executeWithoutResult(tx -> {
            book(email, show.getId(), seat);
            tx.setRollbackOnly();
        });
        assertThat(log).doesNotContain("[AUDIT] BOOKING_CREATED");
    }

    @Test
    void aFailingEventHandlerDoesNotUndoTheBooking() {
        boolean[] called = {false};
        var broken = TransactionalApplicationListener.<BookingCreatedEvent>forPayload(event -> {
            called[0] = true;
            throw new IllegalStateException("history is down");
        });
        events.addApplicationListener(broken);
        try {
            showEntity show = newShow(LocalDateTime.now().plusDays(2));
            Long booking = book(newUser(), show.getId(), firstSeat(show));
            assertThat(called[0]).isTrue();
            assertThat(bookings.findById(booking)).isPresent();
        } finally {
            events.removeApplicationListener(broken);
        }
    }

    @Test
    void theHealthCheckIsPublicAndGivesNoDetails() throws Exception {
        for (String path : new String[]{"/actuator/health", "/actuator/health/liveness"}) {
            mvc.perform(get(path)).andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("UP"))
                    .andExpect(jsonPath("$.components").doesNotExist());
        }
    }

    @Test
    void serverMetricsAreNotPublic() throws Exception {
        for (String path : new String[]{"/actuator", "/actuator/prometheus", "/actuator/info",
                "/actuator/env", "/actuator/metrics"}) {
            mvc.perform(get(path)).andExpect(status().isUnauthorized());
        }
    }

    @Test
    void onlyListedWebsitesMayCallTheBackend() throws Exception {
        mvc.perform(get("/movies").header("Origin", "https://allowed.example.com"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://allowed.example.com"));
        mvc.perform(options("/payments").header("Origin", "https://allowed.example.com")
                        .header("Access-Control-Request-Method", "POST")
                        .header("Access-Control-Request-Headers", "authorization,content-type"))
                .andExpect(status().isOk());
        mvc.perform(get("/movies").header("Origin", "https://other.example.com"))
                .andExpect(status().isForbidden());
    }
}
