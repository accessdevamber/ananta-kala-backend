package com.anantakala.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.jwt")
public record JwtProperties(
        String secret,
        String issuer,
        long accessTokenExpirationSeconds
) {

    @Override
    public String toString() {
        return "JwtProperties[secret=REDACTED, issuer=" + issuer
                + ", accessTokenExpirationSeconds="
                + accessTokenExpirationSeconds + "]";
    }
}
