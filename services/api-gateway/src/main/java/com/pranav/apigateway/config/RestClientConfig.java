package com.pranav.apigateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class RestClientConfig {

    @Bean
    public RestClient.Builder restClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    public RestClient restClient(RestClient.Builder builder,
                                 @Value("${gateway.http.connect-timeout-ms:2000}") long connectTimeoutMs,
                                 @Value("${gateway.http.read-timeout-ms:5000}") long readTimeoutMs,
                                 @Value("${gateway.security.internal-service-token}") String internalServiceToken) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(connectTimeoutMs));
        requestFactory.setReadTimeout(Duration.ofMillis(readTimeoutMs));

        return builder.requestFactory(requestFactory)
                .requestInterceptor(new GatewayHeaderPropagationInterceptor(internalServiceToken))
                .build();
    }
}
