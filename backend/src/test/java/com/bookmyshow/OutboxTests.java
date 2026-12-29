package com.bookmyshow;

import com.bookmyshow.kafka.BookingEventProducer;
import com.bookmyshow.kafka.KafkaTopicConfig;
import com.bookmyshow.kafka.OutboxSender;
import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.repository.outboxRepository;
import com.bookmyshow.support.IntegrationTest;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Events are saved with the booking and sent afterwards (plan step 5.6). Kafka itself is a stand-in here. */
class OutboxTests extends IntegrationTest {

    private static final LocalDateTime TIME = LocalDateTime.of(2027, 1, 2, 18, 30);

    @Autowired private outboxRepository outbox;
    @Autowired private ObjectMapper json;
    @Autowired private PlatformTransactionManager transactions;

    @SuppressWarnings("unchecked")
    private final KafkaTemplate<String, Object> kafka = mock(KafkaTemplate.class);
    private BookingEventProducer producer;
    private OutboxSender sender;

    @BeforeEach
    void withKafkaOn() {
        producer = new BookingEventProducer(outbox, json, null, true);
        sender = new OutboxSender(outbox, kafka, json, true);
    }

    @AfterEach
    void leaveNothingBehind() {
        outbox.deleteAll();
    }

    @Test
    void anEventIsSentOnceAndThenRemoved() {
        when(kafka.send(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));
        producer.publishBookingCancelled(event("SS-1"));

        sender.send();
        sender.send();

        verify(kafka, times(1)).send(KafkaTopicConfig.TOPIC_BOOKING_CANCELLED, "SS-1", event("SS-1"));
        assertThat(outbox.count()).isZero();
    }

    @Test
    void whileKafkaIsDownEventsWaitInOrder() {
        when(kafka.send(any(), any(), any())).thenThrow(new KafkaException("down"))
                .thenReturn(CompletableFuture.completedFuture(null));
        producer.publishBookingCancelled(event("SS-1"));
        producer.publishBookingCancelled(event("SS-2"));

        sender.send();
        assertThat(outbox.count()).isEqualTo(2);
        sender.send();

        assertThat(outbox.count()).isZero();
        var order = inOrder(kafka);
        order.verify(kafka, times(2)).send(any(), eq("SS-1"), any());
        order.verify(kafka).send(any(), eq("SS-2"), any());
    }

    @Test
    void aBookingThatIsNotSavedSendsNothing() {
        new TransactionTemplate(transactions).executeWithoutResult(transaction -> {
            producer.publishBookingCancelled(event("SS-1"));
            transaction.setRollbackOnly();
        });
        assertThat(outbox.count()).isZero();
    }

    private static BookingCancelledEvent event(String reference) {
        return new BookingCancelledEvent(1L, reference, "a@example.com", "A", TIME, "Test Movie", TIME, null);
    }
}
