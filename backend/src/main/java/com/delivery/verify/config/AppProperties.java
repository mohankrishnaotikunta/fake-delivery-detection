package com.delivery.verify.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Secrets come from environment variables, never from source control in production. */
@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Signing signing, String corsOrigins) {
    public record Jwt(String secret, long expirationMinutes) {}
    public record Signing(String secret) {}
}
