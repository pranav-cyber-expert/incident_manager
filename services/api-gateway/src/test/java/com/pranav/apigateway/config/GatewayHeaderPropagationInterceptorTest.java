package com.pranav.apigateway.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class GatewayHeaderPropagationInterceptorTest {

    @AfterEach
    void tearDown() {
        MDC.clear();
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void shouldPropagateCorrelationIdAndAuthorizationHeader() throws Exception {
        GatewayHeaderPropagationInterceptor interceptor = new GatewayHeaderPropagationInterceptor("internal-token");
        HttpHeaders headers = new HttpHeaders();
        HttpRequest downstreamRequest = mock(HttpRequest.class);
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        MockHttpServletRequest currentRequest = new MockHttpServletRequest();
        currentRequest.addHeader(HttpHeaders.AUTHORIZATION, "Bearer test-token");
        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(currentRequest));
        MDC.put("correlationId", "corr-123");

        when(downstreamRequest.getHeaders()).thenReturn(headers);

        interceptor.intercept(downstreamRequest, new byte[0], execution);

        assertThat(headers.getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER)).isEqualTo("corr-123");
        assertThat(headers.getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer test-token");
        assertThat(headers.getFirst(GatewayHeaderPropagationInterceptor.INTERNAL_SERVICE_TOKEN_HEADER)).isEqualTo("internal-token");
        verify(execution).execute(any(HttpRequest.class), any(byte[].class));
    }

    @Test
    void shouldSkipAuthorizationHeaderWhenNoCurrentRequestExists() throws Exception {
        GatewayHeaderPropagationInterceptor interceptor = new GatewayHeaderPropagationInterceptor("internal-token");
        HttpHeaders headers = new HttpHeaders();
        HttpRequest downstreamRequest = mock(HttpRequest.class);
        ClientHttpRequestExecution execution = mock(ClientHttpRequestExecution.class);
        MDC.put("correlationId", "corr-456");

        when(downstreamRequest.getHeaders()).thenReturn(headers);

        interceptor.intercept(downstreamRequest, new byte[0], execution);

        assertThat(headers.getFirst(CorrelationIdFilter.CORRELATION_ID_HEADER)).isEqualTo("corr-456");
        assertThat(headers.getFirst(HttpHeaders.AUTHORIZATION)).isNull();
        assertThat(headers.getFirst(GatewayHeaderPropagationInterceptor.INTERNAL_SERVICE_TOKEN_HEADER)).isEqualTo("internal-token");
        verify(execution).execute(any(HttpRequest.class), any(byte[].class));
    }
}
