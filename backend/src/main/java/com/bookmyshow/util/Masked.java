package com.bookmyshow.util;

/** Personal data written so that a log does not give it away. */
public final class Masked {

    private Masked() {}

    /** raj@example.com becomes r***@example.com */
    public static String email(String email) {
        int at = email == null ? -1 : email.indexOf('@');
        return at < 1 ? "***" : email.charAt(0) + "***" + email.substring(at);
    }
}
