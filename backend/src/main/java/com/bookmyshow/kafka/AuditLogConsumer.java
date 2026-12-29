package com.bookmyshow.kafka;

import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
import com.bookmyshow.mongo.BookingHistoryStore;
import com.bookmyshow.util.Masked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * OBSERVER PATTERN: Second independent observer listening to the same topics.
 * Demonstrates how multiple consumers can independently react to the same event
 * without any coupling between them — a key benefit of event-driven architecture.
 * It writes to the log and to the booking history in MongoDB.
 */
@Component
public class AuditLogConsumer {

    private static final Logger log = LoggerFactory.getLogger(AuditLogConsumer.class);

    private final BookingHistoryStore history;

    public AuditLogConsumer(BookingHistoryStore history) {
        this.history = history;
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_BOOKING_CREATED, groupId = "audit-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void auditBookingCreated(@Payload BookingCreatedEvent event) {
        log.info("[AUDIT] BOOKING_CREATED | ref={} | userId={} | showId={} | seats={} | amount={}",
                event.bookingReference(), event.userId(), event.showId(),
                event.seatLabels(), event.totalAmount());
        history.record(event);
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_PAYMENT_COMPLETED, groupId = "audit-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void auditPaymentCompleted(@Payload PaymentCompletedEvent event) {
        log.info("[AUDIT] PAYMENT_COMPLETED | ref={} | method={} | txn={} | amount={}",
                event.bookingReference(), event.paymentMethod(),
                event.transactionReference(), event.amount());
        history.record(event);
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_BOOKING_CANCELLED, groupId = "audit-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void auditBookingCancelled(@Payload BookingCancelledEvent event) {
        log.info("[AUDIT] BOOKING_CANCELLED | ref={} | user={}",
                event.bookingReference(), Masked.email(event.userEmail()));
        history.record(event);
    }
}
