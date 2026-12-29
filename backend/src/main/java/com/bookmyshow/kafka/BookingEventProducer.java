package com.bookmyshow.kafka;

import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.kafka.event.NotificationEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
import com.bookmyshow.repository.outboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

/**
 * OBSERVER PATTERN (Producer side): The booking/payment services publish domain
 * events without knowing who consumes them. Consumers (notification, logging)
 * react independently — classic publish/subscribe Observer implementation via Kafka.
 * OUTBOX PATTERN: the event is saved in the same transaction as the booking or payment, and
 * OutboxSender sends it afterwards. Kafka can be down without stopping anyone from booking.
 *
 * Without Kafka (app.kafka.enabled=false) the same consumers get the events directly,
 * once the booking or payment has been saved.
 */
@Component
public class BookingEventProducer {

    private final outboxRepository outbox;
    private final ObjectMapper json;
    private final ApplicationEventPublisher localEvents;
    private final boolean kafkaEnabled;

    public BookingEventProducer(outboxRepository outbox, ObjectMapper json,
                                ApplicationEventPublisher localEvents,
                                @Value("${app.kafka.enabled:true}") boolean kafkaEnabled) {
        this.outbox = outbox;
        this.json = json;
        this.localEvents = localEvents;
        this.kafkaEnabled = kafkaEnabled;
    }

    public void publishBookingCreated(BookingCreatedEvent event) {
        publish(KafkaTopicConfig.TOPIC_BOOKING_CREATED, event.bookingReference(), event);
    }

    public void publishPaymentCompleted(PaymentCompletedEvent event) {
        publish(KafkaTopicConfig.TOPIC_PAYMENT_COMPLETED, event.bookingReference(), event);
    }

    public void publishNotification(NotificationEvent event) {
        publish(KafkaTopicConfig.TOPIC_NOTIFICATION, event.recipientEmail(), event);
    }

    public void publishBookingCancelled(BookingCancelledEvent event) {
        publish(KafkaTopicConfig.TOPIC_BOOKING_CANCELLED, event.bookingReference(), event);
    }

    private void publish(String topic, String key, Object event) {
        if (!kafkaEnabled) {
            localEvents.publishEvent(event);
            return;
        }
        try {
            outbox.save(new OutboxEvent(topic, key, event.getClass().getSimpleName(), json.writeValueAsString(event)));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot store " + event.getClass().getSimpleName(), e);
        }
    }
}
