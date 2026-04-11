package com.pranav.reportingservice.config;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class InternalServiceTokenFilterTest {

    @Test
    void shouldRejectMissingInternalToken() throws Exception {
        InternalServiceTokenFilter filter = new InternalServiceTokenFilter("expected-token");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/reporting/summary");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(401);
        assertThat(response.getContentAsString()).contains("UNAUTHORIZED_SERVICE_CALL");
        verifyNoInteractions(filterChain);
    }

    @Test
    void shouldAllowValidInternalToken() throws Exception {
        InternalServiceTokenFilter filter = new InternalServiceTokenFilter("expected-token");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/reporting/summary");
        request.addHeader(InternalServiceTokenFilter.INTERNAL_SERVICE_TOKEN_HEADER, "expected-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(200);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void shouldAllowActuatorHealthWithoutInternalToken() throws Exception {
        InternalServiceTokenFilter filter = new InternalServiceTokenFilter("expected-token");
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/actuator/health");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain filterChain = mock(FilterChain.class);

        filter.doFilter(request, response, filterChain);

        assertThat(response.getStatus()).isEqualTo(200);
        verify(filterChain).doFilter(request, response);
    }
}
