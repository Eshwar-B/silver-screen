package com.bookmyshow.service;

import com.bookmyshow.designpattern.factory.PaymentStrategyFactory;
import com.bookmyshow.entity.paymentMethodEnum;
import com.bookmyshow.exception.PaymentFailedException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/**
 * The only place that talks to the payment provider.
 * CIRCUIT BREAKER: after repeated failures it stops asking the provider for a while. Only real
 * provider failures count, because our own checks run before. A charge is never repeated here:
 * a failed answer can arrive after the money was taken.
 */
@Component
public class PaymentGateway {

    private final PaymentStrategyFactory strategies;

    public PaymentGateway(PaymentStrategyFactory strategies) {
        this.strategies = strategies;
    }

    /** Returns the provider's transaction reference. */
    @CircuitBreaker(name = "paymentGateway", fallbackMethod = "unavailable")
    public String charge(paymentMethodEnum method, Long bookingId, BigDecimal amount) {
        return strategies.getStrategy(method).processPayment(bookingId, amount);
    }

    @CircuitBreaker(name = "paymentGateway")
    public boolean refund(paymentMethodEnum method, String transactionReference, BigDecimal amount) {
        return strategies.getStrategy(method).refund(transactionReference, amount);
    }

    private String unavailable(paymentMethodEnum method, Long bookingId, BigDecimal amount, CallNotPermittedException open) {
        throw new PaymentFailedException("Payments are not available right now. Please try again in a minute.");
    }
}
