package com.bookmyshow.mongo;

import com.bookmyshow.dto.BookingHistoryDto;
import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.kafka.event.BookingCreatedEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.UpdateOptions;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.bson.Document;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Date;

import static com.mongodb.client.model.Filters.eq;

/**
 * The booking_history collection: one document per booking, with the booking's MySQL id as _id.
 * Each step fills its own fields, so a step that arrives twice or out of order does no harm.
 * People are stored by user id only, without name or email.
 */
@Component
public class BookingHistoryStore {

    private final Mongo mongo;

    public BookingHistoryStore(Mongo mongo) {
        this.mongo = mongo;
    }

    @CircuitBreaker(name = "mongodb", fallbackMethod = "notRecorded")
    public void record(BookingCreatedEvent event) {
        set(event.bookingId(), new Document("reference", event.bookingReference())
                .append("userId", event.userId())
                .append("movie", event.movieTitle())
                .append("theatre", event.theatreName())
                .append("showTime", event.showStartTime())
                .append("seats", event.seatLabels())
                .append("amount", event.totalAmount())
                .append("bookedAt", event.createdAt()));
    }

    @CircuitBreaker(name = "mongodb", fallbackMethod = "notRecorded")
    public void record(PaymentCompletedEvent event) {
        set(event.bookingId(), new Document("reference", event.bookingReference())
                .append("paymentMethod", event.paymentMethod())
                .append("paidAt", event.paidAt()));
    }

    @CircuitBreaker(name = "mongodb", fallbackMethod = "notRecorded")
    public void record(BookingCancelledEvent event) {
        set(event.bookingId(), new Document("reference", event.bookingReference())
                .append("cancelledAt", event.cancelledAt()));
    }

    /** Every step is null for a booking made before history was kept. */
    @CircuitBreaker(name = "mongodb", fallbackMethod = "notAvailable")
    public BookingHistoryDto find(Long bookingId) {
        Document found = bookings().find(eq("_id", bookingId)).first();
        Document steps = found == null ? new Document() : found;
        return new BookingHistoryDto(time(steps, "bookedAt"), time(steps, "paidAt"),
                steps.getString("paymentMethod"), time(steps, "cancelledAt"));
    }

    private void set(Long bookingId, Document fields) {
        bookings().updateOne(eq("_id", bookingId), new Document("$set", fields), new UpdateOptions().upsert(true));
    }

    private MongoCollection<Document> bookings() {
        return mongo.collection("booking_history");
    }

    /** The driver writes a local time as if it were UTC, so it has to be read back the same way. */
    private static LocalDateTime time(Document document, String field) {
        Date date = document.getDate(field);
        return date == null ? null : LocalDateTime.ofInstant(date.toInstant(), ZoneOffset.UTC);
    }

    // ── Used when MongoDB is off or fails ──

    private void notRecorded(BookingCreatedEvent event, Throwable cause) {
        mongo.failed("recording booking " + event.bookingReference(), cause);
    }

    private void notRecorded(PaymentCompletedEvent event, Throwable cause) {
        mongo.failed("recording the payment of " + event.bookingReference(), cause);
    }

    private void notRecorded(BookingCancelledEvent event, Throwable cause) {
        mongo.failed("recording the cancellation of " + event.bookingReference(), cause);
    }

    private BookingHistoryDto notAvailable(Long bookingId, Throwable cause) {
        mongo.failed("reading booking history", cause);
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The booking history is not available right now");
    }
}
