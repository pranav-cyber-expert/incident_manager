package com.pranav.slaservice.dto;

import java.time.LocalDateTime;

public record SlaDeadLetterEventResponseDTO(
        Long id,
        String errorMessage,
        int retryCount,
        boolean resolved,
        LocalDateTime failedAt,
        LocalDateTime lastRetriedAt
) {
}
