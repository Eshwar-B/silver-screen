package com.bookmyshow.designpattern.strategy;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

@Component
public class NetBankingPaymentStrategy implements PaymentStrategy {
    private static final Logger log = LoggerFactory.getLogger(NetBankingPaymentStrategy.class);

    @Override
    public String processPayment(Long bookingId, BigDecimal amount) {
        log.info("Processing NetBanking payment for booking {} amount {}", bookingId, amount);
        String txnRef = "NB-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
        log.info("NetBanking payment successful: txnRef={}", txnRef);
        return txnRef;
    }

    @Override
    public boolean refund(String transactionReference, BigDecimal amount) {
        return true;
    }

    @Override
    public String getMethodName() { return "NET_BANKING"; }
}
