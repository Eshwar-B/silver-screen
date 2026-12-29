package com.bookmyshow.util;

import java.time.LocalDateTime;
import java.time.ZoneId;

/** Show times are stored as Indian local time, so compare them with this, not the server's clock. */
public final class IndiaTime {
    private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

    private IndiaTime() { }

    public static LocalDateTime now() { return LocalDateTime.now(ZONE); }
}
