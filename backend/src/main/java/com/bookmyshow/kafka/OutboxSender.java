package com.bookmyshow.kafka;

import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.repository.outboxRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Sends the saved events to Kafka, oldest first, and removes each one once Kafka has it.
 * While Kafka is down they wait here, and bookings go on. An event can arrive twice, never not at all.
 */
@Component
public class OutboxSender {

    private static final Logger log = LoggerFactory.getLogger(OutboxSender.class);
    private static final String EVENTS = BookingCreatedEvent.class.getPackageName() + ".";

    private final outboxRepository outbox;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ObjectMapper json;
    private final boolean kafkaEnabled;

    public OutboxSender(outboxRepository outbox, KafkaTemplate<String, Object> kafkaTemplate, ObjectMapper json,
                        @Value("${app.kafka.enabled:true}") boolean kafkaEnabled) {
        this.outbox = outbox;
        this.kafkaTemplate = kafkaTemplate;
        this.json = json;
        this.kafkaEnabled = kafkaEnabled;
    }

    @Scheduled(fixedDelay = 2000)
    public void sendWhenKafkaIsOn() {
        if (kafkaEnabled) send();
    }

    public void send() {
        for (OutboxEvent event : outbox.findTop100ByOrderById()) {
            try {
                Object payload = json.readValue(event.getPayload(), Class.forName(EVENTS + event.getType()));
                kafkaTemplate.send(event.getTopic(), event.getKey(), payload).get(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.warn("Kafka did not take event {} for {}, trying again soon: {}", event.getId(), event.getTopic(), e.toString());
                return; // keeps the order
            }
            outbox.delete(event);
        }
    }
}
