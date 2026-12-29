package com.bookmyshow.kafka;

import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * OBSERVER PATTERN: Second independent observer listening to the same topics.
 * Demonstrates how multiple consumers can independently react to the same event
 * without any coupling between them — a key benefit of event-driven architecture.
 */
@Component
public class AuditLogConsumer {

    private static final Logger log = LoggerFactory.getLogger(AuditLogConsumer.class);

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_BOOKING_CREATED, groupId = "audit-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void auditBookingCreated(@Payload BookingCreatedEvent event) {
        log.info("[AUDIT] BOOKING_CREATED | ref={} | userId={} | showId={} | seats={} | amount={}",
                event.bookingReference(), event.userId(), event.showId(),
                event.seatLabels(), event.totalAmount());
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_PAYMENT_COMPLETED, groupId = "audit-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void auditPaymentCompleted(@Payload PaymentCompletedEvent event) {
        log.info("[AUDIT] PAYMENT_COMPLETED | ref={} | method={} | txn={} | amount={}",
                event.bookingReference(), event.paymentMethod(),
                event.transactionReference(), event.amount());
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_BOOKING_CANCELLED, groupId = "audit-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void auditBookingCancelled(@Payload BookingCancelledEvent event) {
        log.info("[AUDIT] BOOKING_CANCELLED | ref={} | userId={}",
                event.bookingReference(), event.userEmail());
    }
}
