package com.bookmyshow.designpattern.strategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class UpiPaymentStrategy implements PaymentStrategy {
    private static final Logger log = LoggerFactory.getLogger(UpiPaymentStrategy.class);

    @Override
    public String processPayment(Long bookingId, BigDecimal amount) {
        log.info("Processing UPI payment for booking {} amount {}", bookingId, amount);
        // Simulate UPI gateway call - in production, integrate with actual UPI provider
        String txnRef = "UPI-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        log.info("UPI payment successful: txnRef={}", txnRef);
        return txnRef;
    }

    @Override
    public boolean refund(String transactionReference, BigDecimal amount) {
        log.info("Processing UPI refund for txn {} amount {}", transactionReference, amount);
        return true; // Simulate successful refund
    }

    @Override
    public String getMethodName() { return "UPI"; }
}
