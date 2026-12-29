package com.bookmyshow.designpattern.strategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class WalletPaymentStrategy implements PaymentStrategy {
    private static final Logger log = LoggerFactory.getLogger(WalletPaymentStrategy.class);

    @Override
    public String processPayment(Long bookingId, BigDecimal amount) {
        log.info("Processing Wallet payment for booking {} amount {}", bookingId, amount);
        String txnRef = "WALLET-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        log.info("Wallet payment successful: txnRef={}", txnRef);
        return txnRef;
    }

    @Override
    public boolean refund(String transactionReference, BigDecimal amount) {
        log.info("Processing Wallet refund for txn {} amount {}", transactionReference, amount);
        return true;
    }

    @Override
    public String getMethodName() { return "WALLET"; }
}
