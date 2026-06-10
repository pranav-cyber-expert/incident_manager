package com.pranav.reportingservice.dto;

import java.time.LocalDateTime;

public record ReportingDeadLetterEventResponseDTO(
        Long id,
        String errorMessage,
        int retryCount,
        boolean resolved,
        LocalDateTime failedAt,
        LocalDateTime lastRetriedAt
) {
}
