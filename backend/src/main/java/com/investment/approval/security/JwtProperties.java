package com.investment.approval.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * Configurable JWT settings. The access-token lifetime is externalized so it can be tuned
 * per environment without rebuilding (for example {@code JWT_ACCESS_TOKEN_TTL=PT2H}).
 */
@ConfigurationProperties(prefix = "app.security.jwt")
public record JwtProperties(Duration accessTokenTtl) {
}
