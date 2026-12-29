package com.bookmyshow.mail;

import com.bookmyshow.entity.userEntity;
import com.bookmyshow.kafka.event.BookingCancelledEvent;
import com.bookmyshow.kafka.event.PaymentCompletedEvent;
import com.bookmyshow.repository.userRepository;
import com.bookmyshow.security.EmailLink;
import com.bookmyshow.security.jwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * What the emails say. Anyone can sign up with someone else's address, so until it is confirmed it only gets
 * the two emails with a link, and those do not repeat anything that was typed in, such as the name.
 */
@Component
public class Emails {

    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy, h:mm a", Locale.ENGLISH);
    private static final String DEMO = """

            --
            Silver Screen is a student project. No real money was taken, and its tickets are not valid at any theatre.
            """;

    private final Mailer mailer;
    private final jwtService jwtService;
    private final userRepository users;
    private final String site;

    public Emails(Mailer mailer, jwtService jwtService, userRepository users,
                  @Value("${app.site-url:http://localhost:3000}") String site) {
        this.mailer = mailer;
        this.jwtService = jwtService;
        this.users = users;
        this.site = site.strip().replaceAll("/+$", "");
    }

    public void confirmAddress(userEntity user) {
        mailer.send(user.getEmail(), "Confirm your email address", """
                Someone signed up at Silver Screen with this email address.

                If that was you, open this link to get your tickets by email. It works for 3 days:
                %s

                If it was not you, ignore this email. You will not get any others.
                """.formatted(link("/confirm-email", user, EmailLink.CONFIRM_EMAIL)));
    }

    public void resetPassword(userEntity user) {
        mailer.send(user.getEmail(), "Choose a new password", """
                Someone asked for a new password for your Silver Screen account.

                If that was you, open this link to choose one. It works once, and for 30 minutes:
                %s

                If it was not you, ignore this email. Your password stays as it is.
                """.formatted(link("/reset-password", user, EmailLink.RESET_PASSWORD)));
    }

    public void passwordChanged(userEntity user) {
        if (!user.isEmailConfirmed()) return;
        mailer.send(user.getEmail(), "Your password was changed", """
                The password of your Silver Screen account was just changed, and your other devices were signed out.

                If that was not you, choose a new password at once:
                %s/forgot-password
                """.formatted(site));
    }

    public void ticket(PaymentCompletedEvent event) {
        sendIfConfirmed(event.userEmail(), "Your ticket for " + event.movieTitle(), """
                Hi %s,

                Your payment went through, and your seats are booked.

                %s
                %s, %s
                %s
                Seats: %s
                Paid: ₹%s
                Booking reference: %s

                Open your ticket with the QR code, or cancel the booking:
                %s/bookings/%d
                """.formatted(event.userName(), event.movieTitle(), event.theatreName(), event.screenName(), when(event.showStartTime()),
                String.join(", ", event.seatLabels()), event.amount(), event.bookingReference(), site, event.bookingId()) + DEMO);
    }

    public void refund(BookingCancelledEvent event) {
        sendIfConfirmed(event.userEmail(), "Your booking for " + event.movieTitle() + " is cancelled", """
                Hi %s,

                Booking %s for %s on %s is cancelled.
                The full amount of ₹%s goes back the way you paid.
                """.formatted(event.userName(), event.bookingReference(), event.movieTitle(), when(event.showStartTime()),
                event.refundAmount()) + DEMO);
    }

    private void sendIfConfirmed(String email, String subject, String text) {
        if (mailer.isOn() && users.findByEmail(email).filter(userEntity::isEmailConfirmed).isPresent()) {
            mailer.send(email, subject, text);
        }
    }

    /** The part after # stays in the browser: it reaches no server and no log. */
    private String link(String page, userEntity user, EmailLink kind) {
        return site + page + "#" + jwtService.generateLink(user, kind);
    }

    private static String when(LocalDateTime time) {
        return time.format(WHEN);
    }
}
