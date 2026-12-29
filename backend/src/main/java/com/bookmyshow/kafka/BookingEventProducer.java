package com.bookmyshow.kafka;

import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.kafka.event.NotificationEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/**
 * OBSERVER PATTERN (Producer side): The booking/payment services publish domain
 * events without knowing who consumes them. Consumers (notification, logging)
 * react independently — classic publish/subscribe Observer implementation via Kafka.
 *
 * Without Kafka (app.kafka.enabled=false) the same consumers get the events directly,
 * once the booking or payment has been saved.
 */
@Component
public class BookingEventProducer {

    private static final Logger log = LoggerFactory.getLogger(BookingEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final ApplicationEventPublisher localEvents;
    private final boolean kafkaEnabled;

    public BookingEventProducer(KafkaTemplate<String, Object> kafkaTemplate,
                                ApplicationEventPublisher localEvents,
                                @Value("${app.kafka.enabled:true}") boolean kafkaEnabled) {
        this.kafkaTemplate = kafkaTemplate;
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
        kafkaTemplate.send(topic, key, event).whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish to {} for {}: {}", topic, key, ex.getMessage());
            } else {
                log.info("Published to {}: key={} partition={} offset={}", topic, key,
                        result.getRecordMetadata().partition(), result.getRecordMetadata().offset());
            }
        });
    }
}
