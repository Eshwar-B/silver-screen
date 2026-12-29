package com.bookmyshow.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables Spring's {@link org.springframework.scheduling.annotation.Scheduled @Scheduled}
 * support for periodic tasks like releasing expired seat locks.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
