package com.bookmyshow.designpattern.strategy;

import java.math.BigDecimal;

/**
 * STRATEGY PATTERN: Defines the contract for all payment method implementations.
 * Each concrete strategy (UPI, Card, Wallet) handles payment differently,
 * but the booking service treats them all the same via this interface.
 * This makes it trivially easy to add new payment methods (e.g. Razorpay, PayPal)
 * without modifying the booking or payment service.
 */
public interface PaymentStrategy {

    /**
     * Process a payment and return a transaction reference.
     */
    String processPayment(Long bookingId, BigDecimal amount);

    /**
     * Refund a previously made payment.
     */
    boolean refund(String transactionReference, BigDecimal amount);

    /**
     * Returns the method name for logging/storage.
     */
    String getMethodName();
}
