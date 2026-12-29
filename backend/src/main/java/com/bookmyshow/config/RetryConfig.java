package com.bookmyshow.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.retry.annotation.EnableRetry;

@Configuration
// Before the transaction starts, so that every try gets a new one and sees the latest seats
@EnableRetry(order = Ordered.LOWEST_PRECEDENCE - 1)
public class RetryConfig {
    // Enables @Retryable on bookingService for optimistic lock retry
}
