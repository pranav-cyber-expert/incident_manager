package com.pranav.apigateway.config;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.io.IOException;

public class GatewayHeaderPropagationInterceptor implements ClientHttpRequestInterceptor {

    public static final String INTERNAL_SERVICE_TOKEN_HEADER = "X-Internal-Service-Token";

    private final String internalServiceToken;

    public GatewayHeaderPropagationInterceptor(@Value("${gateway.security.internal-service-token}") String internalServiceToken) {
        this.internalServiceToken = internalServiceToken;
    }

    @Override
    public ClientHttpResponse intercept(HttpRequest request,
                                        byte[] body,
                                        ClientHttpRequestExecution execution) throws IOException {
        String correlationId = MDC.get("correlationId");
        if (correlationId != null && !correlationId.isBlank()) {
            request.getHeaders().set(CorrelationIdFilter.CORRELATION_ID_HEADER, correlationId);
        }

        String authorization = currentAuthorizationHeader();
        if (authorization != null && !authorization.isBlank()) {
            request.getHeaders().set(HttpHeaders.AUTHORIZATION, authorization);
        }

        if (internalServiceToken != null && !internalServiceToken.isBlank()) {
            request.getHeaders().set(INTERNAL_SERVICE_TOKEN_HEADER, internalServiceToken);
        }

        return execution.execute(request, body);
    }

    private String currentAuthorizationHeader() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        HttpServletRequest currentRequest = attributes.getRequest();
        return currentRequest.getHeader(HttpHeaders.AUTHORIZATION);
    }
}
