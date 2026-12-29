package com.bookmyshow;

import com.bookmyshow.kafka.KafkaTopicConfig;
import com.bookmyshow.kafka.event.BookingCancelledEvent;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static com.bookmyshow.kafka.KafkaTopicConfig.DEAD_LETTERS;
import static com.bookmyshow.kafka.KafkaTopicConfig.TOPIC_BOOKING_CANCELLED;
import static org.assertj.core.api.Assertions.assertThat;

/** One bad message must not hold up the ones behind it (plan step 5.7). Uses a real Kafka inside the test. */
@SpringJUnitConfig(classes = {KafkaTopicConfig.class, KafkaErrorTests.Listener.class})
@EmbeddedKafka(partitions = 1, bootstrapServersProperty = "spring.kafka.bootstrap-servers",
        topics = {TOPIC_BOOKING_CANCELLED, TOPIC_BOOKING_CANCELLED + DEAD_LETTERS})
class KafkaErrorTests {

    @Autowired private EmbeddedKafkaBroker kafka;
    @Autowired private KafkaTemplate<String, Object> template;
    @Autowired private Listener listener;

    @Test
    void badMessagesArePutAsideAndTheNextOnesArrive() {
        var bytes = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(KafkaTestUtils.producerProps(kafka),
                new StringSerializer(), new ByteArraySerializer()));
        bytes.send(new ProducerRecord<>(TOPIC_BOOKING_CANCELLED, "unreadable", "{not json".getBytes(StandardCharsets.UTF_8))).join();
        template.send(TOPIC_BOOKING_CANCELLED, "breaks", event("BREAKS")).join();
        template.send(TOPIC_BOOKING_CANCELLED, "good", event("GOOD")).join();

        assertThat(listener.nextGood()).isEqualTo("GOOD");
        assertThat(listener.tries).containsExactly("BREAKS", "BREAKS", "BREAKS", "GOOD"); // tried twice more
        assertThat(putAside(2)).extracting(ConsumerRecord::key).containsExactly("unreadable", "breaks");
    }

    private static BookingCancelledEvent event(String reference) {
        return new BookingCancelledEvent(1L, reference, "user@example.com", "Test User", LocalDateTime.now(), "Test Movie", LocalDateTime.now(), null);
    }

    private List<ConsumerRecord<String, byte[]>> putAside(int expected) {
        var settings = KafkaTestUtils.consumerProps(kafka, "test", true);
        try (Consumer<String, byte[]> consumer = new DefaultKafkaConsumerFactory<>(settings, new StringDeserializer(),
                new ByteArrayDeserializer()).createConsumer()) {
            kafka.consumeFromAnEmbeddedTopic(consumer, TOPIC_BOOKING_CANCELLED + DEAD_LETTERS);
            var records = KafkaTestUtils.getRecords(consumer, Duration.ofSeconds(10), expected);
            return List.copyOf(records.records(new org.apache.kafka.common.TopicPartition(TOPIC_BOOKING_CANCELLED + DEAD_LETTERS, 0)));
        }
    }

    @EnableKafka
    static class Listener {

        final Queue<String> tries = new ConcurrentLinkedQueue<>();
        private final BlockingQueue<String> good = new LinkedBlockingQueue<>();

        @KafkaListener(topics = TOPIC_BOOKING_CANCELLED, groupId = "test-listener")
        void onCancelled(BookingCancelledEvent event) {
            tries.add(event.bookingReference());
            if (event.bookingReference().equals("BREAKS")) throw new IllegalStateException("This event always fails");
            good.add(event.bookingReference());
        }

        String nextGood() {
            try {
                return good.poll(20, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
