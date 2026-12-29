package com.bookmyshow.designpattern.builder;

import com.bookmyshow.entity.bookingEntity;
import com.bookmyshow.entity.bookingStatusEnum;
import com.bookmyshow.entity.showEntity;
import com.bookmyshow.entity.userEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * BUILDER PATTERN: Booking creation involves multiple mandatory fields and
 * complex validation. The Builder prevents "telescoping constructor" anti-pattern
 * and ensures a booking is always constructed in a valid state.
 *
 * The booking aggregate (entity + reference + amount + status) is assembled
 * step-by-step and only finalized via build(), which validates completeness.
 */
public class BookingBuilder {

    private userEntity user;
    private showEntity show;
    private BigDecimal totalAmount;
    private bookingStatusEnum status = bookingStatusEnum.INITIATED;
    private String bookingReference;

    private BookingBuilder() {}

    public static BookingBuilder newBooking() {
        return new BookingBuilder();
    }

    public BookingBuilder forUser(userEntity user) {
        this.user = user;
        return this;
    }

    public BookingBuilder forShow(showEntity show) {
        this.show = show;
        return this;
    }

    public BookingBuilder withTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
        return this;
    }

    public BookingBuilder withStatus(bookingStatusEnum status) {
        this.status = status;
        return this;
    }

    public BookingBuilder withBookingReference(String reference) {
        this.bookingReference = reference;
        return this;
    }

    public bookingEntity build() {
        if (user == null) throw new IllegalStateException("Booking must have a user");
        if (show == null) throw new IllegalStateException("Booking must have a show");
        if (totalAmount == null || totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalStateException("Booking must have a positive total amount");
        }

        bookingEntity booking = new bookingEntity();
        booking.setUser(user);
        booking.setShow(show);
        booking.setTotalAmount(totalAmount);
        booking.setBookingStatus(status);
        booking.setBookingReference(
                bookingReference != null ? bookingReference
                        : "BMS-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase()
        );
        booking.setBookedAt(LocalDateTime.now());
        return booking;
    }
}
