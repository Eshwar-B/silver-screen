package com.bookmyshow.kafka;

import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.kafka.event.NotificationEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
import com.bookmyshow.mail.Emails;
import com.bookmyshow.util.Masked;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * OBSERVER PATTERN (Consumer side): Reacts to domain events published by producers.
 * This service is completely decoupled from booking/payment — it only knows about events.
 * Emails go out when the site has a mail account, see Mailer.
 */
@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    private final Emails emails;

    public NotificationConsumer(Emails emails) {
        this.emails = emails;
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_BOOKING_CREATED, groupId = "notification-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void onBookingCreated(@Payload BookingCreatedEvent event) {
        // No email: whoever holds seats is on the payment page and sees the time left
        log.info("[NOTIFICATION] Seats held for {}", Masked.email(event.userEmail()));
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_PAYMENT_COMPLETED, groupId = "notification-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void onPaymentCompleted(@Payload PaymentCompletedEvent event) {
        log.info("[NOTIFICATION] Payment completed by {}", Masked.email(event.userEmail()));
        emails.ticket(event);
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_NOTIFICATION, groupId = "notification-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void onNotificationTriggered(@Payload NotificationEvent event) {
        log.info("[NOTIFICATION] type={} to={} subject={}", event.type(), Masked.email(event.recipientEmail()), event.subject());
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_BOOKING_CANCELLED, groupId = "notification-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void onBookingCancelled(@Payload BookingCancelledEvent event) {
        log.info("[NOTIFICATION] Booking cancelled for {}", Masked.email(event.userEmail()));
        if (event.refundAmount() != null) emails.refund(event);
    }
}
