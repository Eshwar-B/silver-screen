package com.bookmyshow.kafka;

import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.kafka.event.NotificationEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;

import java.util.concurrent.CompletableFuture;

/**
 * OBSERVER PATTERN (Producer side): The booking/payment services publish domain
 * events without knowing who consumes them. Consumers (notification, logging)
 * react independently — classic publish/subscribe Observer implementation via Kafka.
 *
 * This decouples the core booking flow from notification/logging concerns entirely.
 */
@Component
public class BookingEventProducer {

    private static final Logger log = LoggerFactory.getLogger(BookingEventProducer.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public BookingEventProducer(KafkaTemplate<String, Object> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publishBookingCreated(BookingCreatedEvent event) {
        CompletableFuture<SendResult<String, Object>> future =
                kafkaTemplate.send(KafkaTopicConfig.TOPIC_BOOKING_CREATED,
                        event.bookingReference(), event);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish BookingCreatedEvent for {}: {}", event.bookingReference(), ex.getMessage());
            } else {
                log.info("Published BookingCreatedEvent: booking={} partition={} offset={}",
                        event.bookingReference(),
                        result.getRecordMetadata().partition(),
                        result.getRecordMetadata().offset());
            }
        });
    }

    public void publishPaymentCompleted(PaymentCompletedEvent event) {
        CompletableFuture<SendResult<String, Object>> future =
                kafkaTemplate.send(KafkaTopicConfig.TOPIC_PAYMENT_COMPLETED,
                        event.bookingReference(), event);
        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Failed to publish PaymentCompletedEvent for {}: {}", event.bookingReference(), ex.getMessage());
            } else {
                log.info("Published PaymentCompletedEvent: booking={}", event.bookingReference());
            }
        });
    }

    public void publishNotification(NotificationEvent event) {
        kafkaTemplate.send(KafkaTopicConfig.TOPIC_NOTIFICATION, event.recipientEmail(), event);
        log.info("Published NotificationEvent: type={} recipient={}", event.type(), event.recipientEmail());
    }

    public void publishBookingCancelled(BookingCancelledEvent event) {
        kafkaTemplate.send(KafkaTopicConfig.TOPIC_BOOKING_CANCELLED, event.bookingReference(), event);
        log.info("Published BookingCancelledEvent: booking={}", event.bookingReference());
    }
}
