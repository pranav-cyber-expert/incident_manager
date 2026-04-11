package com.pranav.apigateway.config;

import com.pranav.apigateway.security.GatewayJwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain gatewaySecurityFilterChain(HttpSecurity http,
                                                          GatewayJwtAuthenticationFilter gatewayJwtAuthenticationFilter) throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
                        .requestMatchers(HttpMethod.POST, "/gateway/notifications/*/retry").hasAnyAuthority("MANAGER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/gateway/sla/policies").hasAnyAuthority("MANAGER", "ADMIN")
                        .requestMatchers("/gateway/**").authenticated()
                        .anyRequest().denyAll()
                )
                .addFilterBefore(gatewayJwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
