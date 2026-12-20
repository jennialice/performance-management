package org.performancemanagement.application.dto;

import java.time.Instant;
import java.util.UUID;

public record NotificationView(
        UUID id,
        String message,
        Instant time
) {}
