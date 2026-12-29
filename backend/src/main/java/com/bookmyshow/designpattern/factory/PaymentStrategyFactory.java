package com.bookmyshow.designpattern.factory;

import com.bookmyshow.designpattern.strategy.CardPaymentStrategy;
import com.bookmyshow.designpattern.strategy.NetBankingPaymentStrategy;
import com.bookmyshow.designpattern.strategy.PaymentStrategy;
import com.bookmyshow.designpattern.strategy.UpiPaymentStrategy;
import com.bookmyshow.designpattern.strategy.WalletPaymentStrategy;
import com.bookmyshow.entity.paymentMethodEnum;
import org.springframework.stereotype.Component;

/**
 * FACTORY PATTERN: Centralizes creation of the correct PaymentStrategy
 * based on the payment method enum. The caller (PaymentService) doesn't
 * need to know about concrete implementations — it just asks the factory.
 *
 * Combined with Strategy Pattern: Factory creates the strategy, strategy
 * executes the payment. This separation means adding a new payment method
 * (e.g. Razorpay) requires only: a new Strategy class + one case here.
 */
@Component
public class PaymentStrategyFactory {

    private final UpiPaymentStrategy upiStrategy;
    private final CardPaymentStrategy cardStrategy;
    private final WalletPaymentStrategy walletStrategy;
    private final NetBankingPaymentStrategy netBankingStrategy;

    public PaymentStrategyFactory(UpiPaymentStrategy upiStrategy,
                                  CardPaymentStrategy cardStrategy,
                                  WalletPaymentStrategy walletStrategy,
                                  NetBankingPaymentStrategy netBankingStrategy) {
        this.upiStrategy = upiStrategy;
        this.cardStrategy = cardStrategy;
        this.walletStrategy = walletStrategy;
        this.netBankingStrategy = netBankingStrategy;
    }

    public PaymentStrategy getStrategy(paymentMethodEnum method) {
        return switch (method) {
            case UPI -> upiStrategy;
            case CARD -> cardStrategy;
            case WALLET -> walletStrategy;
            case NET_BANKING -> netBankingStrategy;
        };
    }
}
