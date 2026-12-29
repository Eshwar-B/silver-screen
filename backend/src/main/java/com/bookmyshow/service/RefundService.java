package com.bookmyshow.service;

import com.bookmyshow.entity.paymentEntity;
import com.bookmyshow.entity.paymentStatusEnum;
import com.bookmyshow.repository.paymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Sends money back. A refund is first saved as REFUND_PENDING together with its reason (a cancelled
 * booking, or lost seats) and sent afterwards, so it is not forgotten if the provider is down.
 */
@Service
public class RefundService {

    private static final Logger log = LoggerFactory.getLogger(RefundService.class);

    private final paymentRepository payments;
    private final PaymentGateway gateway;

    public RefundService(paymentRepository payments, PaymentGateway gateway) {
        this.payments = payments;
        this.gateway = gateway;
    }

    /** Synchronized: the timer and a cancellation must not refund the same payment twice. */
    @Scheduled(initialDelay = 60, fixedDelay = 60, timeUnit = TimeUnit.SECONDS)
    public synchronized void refundPending() {
        for (paymentEntity payment : payments.findByPaymentStatus(paymentStatusEnum.REFUND_PENDING)) {
            try {
                if (gateway.refund(payment.getPaymentMethod(), payment.getTransactionReference(), payment.getAmount())) {
                    payment.setPaymentStatus(paymentStatusEnum.REFUNDED);
                    payments.save(payment);
                    log.info("Refunded payment {}", payment.getId());
                }
            } catch (RuntimeException e) {
                log.warn("Refund of payment {} failed and will be tried again: {}", payment.getId(), e.getMessage());
            }
        }
    }
}
