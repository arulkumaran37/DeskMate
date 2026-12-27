package com.deskmate.dto;

public record AuthResponse(
    String token,
    long expiresInMs,
    UserResponse user
) {
}
