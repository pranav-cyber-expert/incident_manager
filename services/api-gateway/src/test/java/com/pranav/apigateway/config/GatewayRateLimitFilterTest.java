package com.pranav.apigateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class GatewayRateLimitFilterTest {

    @Test
    void shouldRejectRequestsOverPerMinuteLimit() throws Exception {
        GatewayRateLimitFilter filter = new GatewayRateLimitFilter(new ObjectMapper().findAndRegisterModules(), true, 1);
        MockHttpServletRequest firstRequest = new MockHttpServletRequest("GET", "/gateway/reporting/summary");
        firstRequest.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse firstResponse = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(firstRequest, firstResponse, filterChain);

        MockHttpServletRequest secondRequest = new MockHttpServletRequest("GET", "/gateway/reporting/summary");
        secondRequest.setRemoteAddr("10.0.0.1");
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();

        filter.doFilter(secondRequest, secondResponse, filterChain);

        assertThat(firstResponse.getStatus()).isEqualTo(200);
        assertThat(secondResponse.getStatus()).isEqualTo(429);
        assertThat(secondResponse.getContentAsString()).contains("RATE_LIMIT_EXCEEDED");
        verify(filterChain, times(1)).doFilter(firstRequest, firstResponse);
    }

    @Test
    void shouldSkipNonGatewayRoutes() throws Exception {
        GatewayRateLimitFilter filter = new GatewayRateLimitFilter(new ObjectMapper().findAndRegisterModules(), true, 1);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(200);
        verify(filterChain).doFilter(request, response);
    }
}
