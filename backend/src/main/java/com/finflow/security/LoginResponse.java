package com.finflow.security;

public record LoginResponse(
    String accessToken,
    String tokenType,
    long expiresIn
) {}