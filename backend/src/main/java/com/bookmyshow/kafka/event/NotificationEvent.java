package com.bookmyshow.kafka.event;

import java.time.LocalDateTime;

public record NotificationEvent(
        String type,
        String recipientEmail,
        String recipientName,
        String subject,
        String message,
        LocalDateTime triggeredAt
) {}
