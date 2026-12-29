package com.bookmyshow.exception;

/** The booking no longer holds its seats, so it cannot be paid for. */
public class SeatHoldExpiredException extends RuntimeException {
    public SeatHoldExpiredException(String message) { super(message); }
}
