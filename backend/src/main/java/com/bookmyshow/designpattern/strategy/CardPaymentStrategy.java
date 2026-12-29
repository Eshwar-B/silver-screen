package com.bookmyshow.designpattern.strategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class CardPaymentStrategy implements PaymentStrategy {
    private static final Logger log = LoggerFactory.getLogger(CardPaymentStrategy.class);

    @Override
    public String processPayment(Long bookingId, BigDecimal amount) {
        log.info("Processing Card payment for booking {} amount {}", bookingId, amount);
        String txnRef = "CARD-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        log.info("Card payment successful: txnRef={}", txnRef);
        return txnRef;
    }

    @Override
    public boolean refund(String transactionReference, BigDecimal amount) {
        log.info("Processing Card refund for txn {} amount {}", transactionReference, amount);
        return true;
    }

    @Override
    public String getMethodName() { return "CARD"; }
}
