package com.bookmyshow;

import com.bookmyshow.designpattern.strategy.UpiPaymentStrategy;
import com.bookmyshow.entity.*;
import com.bookmyshow.repository.paymentRepository;
import com.bookmyshow.support.IntegrationTest;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** What happens when the payment provider fails (plan steps 5.2 to 5.4). */
class PaymentFailureTests extends IntegrationTest {

    @MockitoSpyBean private UpiPaymentStrategy provider;
    @Autowired private paymentRepository payments;
    @Autowired private CircuitBreakerRegistry breakers;

    private CircuitBreaker breaker;
    private String alice;
    private showEntity show;
    private Long seat;
    private Long booking;

    @BeforeEach
    void setUp() {
        breaker = breakers.circuitBreaker("paymentGateway");
        breaker.reset();
        alice = newUser();
        show = newShow(LocalDateTime.now().plusDays(2));
        seat = firstSeat(show);
        booking = book(alice, show.getId(), seat);
    }

    @Test
    void aFailedPaymentIsSavedAndChargedOnlyOnce() {
        doThrow(new RuntimeException("timeout")).when(provider).processPayment(any(), any());

        assertThatThrownBy(() -> pay(alice, booking)).hasMessageContaining("did not go through");

        verify(provider, times(1)).processPayment(any(), any());
        assertThat(paymentStatus()).isEqualTo(paymentStatusEnum.FAILED);
        assertThat(statusOf(booking)).isEqualTo(bookingStatusEnum.INITIATED);
    }

    @Test
    void afterAFailureTheSameBookingCanBePaid() {
        doThrow(new RuntimeException("timeout")).doCallRealMethod().when(provider).processPayment(any(), any());
        assertThatThrownBy(() -> pay(alice, booking)).isInstanceOf(RuntimeException.class);

        pay(alice, booking);

        assertThat(paymentStatus()).isEqualTo(paymentStatusEnum.SUCCESS);
        assertThat(statusOf(booking)).isEqualTo(bookingStatusEnum.CONFIRMED);
    }

    @Test
    void payingTwiceAtOnceChargesOnce() {
        doAnswer(call -> {
            assertThatThrownBy(() -> pay(alice, booking)).hasMessageContaining("already running");
            return call.callRealMethod();
        }).when(provider).processPayment(any(), any());

        pay(alice, booking);

        verify(provider, times(1)).processPayment(any(), any());
    }

    @Test
    void moneyTakenForLostSeatsGoesBack() {
        doAnswer(call -> {
            bookingService.cancelBooking(alice, booking); // for example in a second tab
            return call.callRealMethod();
        }).when(provider).processPayment(any(), any());

        assertThatThrownBy(() -> pay(alice, booking)).hasMessageContaining("money goes back");

        assertThat(paymentStatus()).isEqualTo(paymentStatusEnum.REFUNDED);
        assertThat(seatRow(show, seat).getStatus()).isEqualTo(seatInventoryStatusEnum.AVAILABLE);
    }

    @Test
    void ourOwnRefusalsAreNotFailuresOfTheProvider() {
        for (int i = 0; i < 12; i++) {
            assertThatThrownBy(() -> pay(newUserFast(), booking)).hasMessageContaining("Not your booking");
        }
        assertThat(breaker.getMetrics().getNumberOfFailedCalls()).isZero();
        assertThat(breaker.getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void afterFiveFailuresTheProviderIsLeftAlone() {
        doThrow(new RuntimeException("down")).when(provider).processPayment(any(), any());
        for (int i = 0; i < 5; i++) {
            assertThatThrownBy(() -> pay(alice, booking)).hasMessageContaining("did not go through");
        }

        assertThatThrownBy(() -> pay(alice, booking)).hasMessageContaining("not available right now");

        verify(provider, times(5)).processPayment(any(), any());
        assertThat(paymentStatus()).isEqualTo(paymentStatusEnum.FAILED);
    }

    private paymentStatusEnum paymentStatus() {
        return payments.findByBookingId(booking).orElseThrow().getPaymentStatus();
    }
}
