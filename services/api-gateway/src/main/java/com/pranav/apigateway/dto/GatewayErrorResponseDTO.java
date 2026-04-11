package com.pranav.apigateway.dto;

import java.time.LocalDateTime;

public class GatewayErrorResponseDTO {

    private final String error;
    private final String message;
    private final String downstreamStatus;
    private final String correlationId;
    private final LocalDateTime timestamp;

    public GatewayErrorResponseDTO(String error,
                                   String message,
                                   String downstreamStatus,
                                   String correlationId,
                                   LocalDateTime timestamp) {
        this.error = error;
        this.message = message;
        this.downstreamStatus = downstreamStatus;
        this.correlationId = correlationId;
        this.timestamp = timestamp;
    }

    public String getError() { return error; }
    public String getMessage() { return message; }
    public String getDownstreamStatus() { return downstreamStatus; }
    public String getCorrelationId() { return correlationId; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
