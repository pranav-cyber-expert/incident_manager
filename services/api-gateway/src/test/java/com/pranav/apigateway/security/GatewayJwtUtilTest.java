package com.pranav.apigateway.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;

class GatewayJwtUtilTest {

    private static final String SECRET = "aW1zLWRldmVsb3BtZW50LWp3dC1zaWduaW5nLXNlY3JldC1tdXN0LWJlLTMyLXBsdXMtYnl0ZXM=";

    private final GatewayJwtUtil gatewayJwtUtil = new GatewayJwtUtil(SECRET);

    @Test
    void shouldValidateAndExtractGatewayJwtClaims() {
        String token = Jwts.builder()
                .setSubject("service.desk@ims.local")
                .claim("role", "SERVICE_DESK")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET)), SignatureAlgorithm.HS256)
                .compact();

        assertThat(gatewayJwtUtil.validateToken(token)).isTrue();
        assertThat(gatewayJwtUtil.extractEmail(token)).isEqualTo("service.desk@ims.local");
        assertThat(gatewayJwtUtil.extractRole(token)).isEqualTo("SERVICE_DESK");
    }

    @Test
    void shouldRejectInvalidToken() {
        assertThat(gatewayJwtUtil.validateToken("not-a-token")).isFalse();
    }
}
