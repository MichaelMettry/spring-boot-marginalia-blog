package dev.marginalia.dto;

/** Returned by both register and login; {@code expiresIn} is in seconds. */
public record AuthResponse(String token, long expiresIn, UserDto user) {
}
