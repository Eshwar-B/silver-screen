package com.bookmyshow.security;

import java.time.Duration;

/** What a link in an email is for, and how long it works. */
public enum EmailLink {
    CONFIRM_EMAIL(Duration.ofDays(3)),
    RESET_PASSWORD(Duration.ofMinutes(30));

    final Duration validFor;

    EmailLink(Duration validFor) {
        this.validFor = validFor;
    }
}
