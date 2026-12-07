package com.investment.approval.security;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds) {
}
