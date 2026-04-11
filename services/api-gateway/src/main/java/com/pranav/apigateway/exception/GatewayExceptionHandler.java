package com.pranav.apigateway.exception;

import com.pranav.apigateway.dto.GatewayErrorResponseDTO;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@RestControllerAdvice
public class GatewayExceptionHandler {

    @ExceptionHandler(DownstreamServiceException.class)
    public ResponseEntity<GatewayErrorResponseDTO> handleDownstreamServiceException(DownstreamServiceException ex) {
        GatewayErrorResponseDTO response = new GatewayErrorResponseDTO(
                "DOWNSTREAM_SERVICE_ERROR",
                ex.getMessage(),
                ex.getDownstreamStatus(),
                MDC.get("correlationId"),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(response);
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<GatewayErrorResponseDTO> handleIllegalStateException(IllegalStateException ex) {
        GatewayErrorResponseDTO response = new GatewayErrorResponseDTO(
                "GATEWAY_ERROR",
                ex.getMessage(),
                null,
                MDC.get("correlationId"),
                LocalDateTime.now()
        );
        return ResponseEntity.status(HttpStatus.BAD_GATEWAY).body(response);
    }
}
