package com.bookmyshow.kafka;

import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.kafka.event.NotificationEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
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
 * In production this would integrate with SendGrid/SES/Firebase for actual notifications.
 */
@Component
public class NotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(NotificationConsumer.class);

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_BOOKING_CREATED, groupId = "notification-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void onBookingCreated(@Payload BookingCreatedEvent event) {
        log.info("[NOTIFICATION] Seats held - telling {}", Masked.email(event.userEmail()));
        sendSeatsHeldEmail(event);
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_PAYMENT_COMPLETED, groupId = "notification-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void onPaymentCompleted(@Payload PaymentCompletedEvent event) {
        log.info("[NOTIFICATION] Payment completed - sending ticket to {}", Masked.email(event.userEmail()));
        sendTicketEmail(event);
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_NOTIFICATION, groupId = "notification-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void onNotificationTriggered(@Payload NotificationEvent event) {
        log.info("[NOTIFICATION] type={} to={} subject={}", event.type(), Masked.email(event.recipientEmail()), event.subject());
        // In production: call email/SMS provider here
    }

    @KafkaListener(topics = KafkaTopicConfig.TOPIC_BOOKING_CANCELLED, groupId = "notification-group",
            containerFactory = "kafkaListenerContainerFactory")
    @TransactionalEventListener(fallbackExecution = true) // used when Kafka is off
    public void onBookingCancelled(@Payload BookingCancelledEvent event) {
        log.info("[NOTIFICATION] Booking cancelled - notifying {}", Masked.email(event.userEmail()));
        sendCancellationEmail(event);
    }

    private void sendSeatsHeldEmail(BookingCreatedEvent event) {
        log.info("""
                [EMAIL SIMULATION]
                To: {}
                Subject: Your seats are held - {}
                Hi {},
                Booking {} for {} on {} is held for 10 minutes. Pay in time to keep it.
                Seats: {} | Total: ₹{}
                """,
                Masked.email(event.userEmail()), event.bookingReference(), event.userName(),
                event.bookingReference(), event.movieTitle(), event.showStartTime(),
                event.seatLabels(), event.totalAmount());
    }

    private void sendTicketEmail(PaymentCompletedEvent event) {
        log.info("""
                [EMAIL SIMULATION]
                To: {}
                Subject: Payment Successful & Ticket - Booking {}
                Hi {},
                Payment of ₹{} via {} successful. Txn: {}
                Your e-ticket is ready. Enjoy the show!
                """,
                Masked.email(event.userEmail()), event.bookingReference(), event.userName(),
                event.amount(), event.paymentMethod(), event.transactionReference());
    }

    private void sendCancellationEmail(BookingCancelledEvent event) {
        log.info("[EMAIL SIMULATION] Cancellation email sent to {} for booking {}",
                Masked.email(event.userEmail()), event.bookingReference());
    }
}
