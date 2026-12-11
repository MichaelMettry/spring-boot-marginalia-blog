package dev.marginalia.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

/** Typed, validated settings under the {@code app.*} prefix. A missing JWT secret stops the application at startup. */
@ConfigurationProperties(prefix = "app")
@Validated
public record AppProperties(@Valid @NotNull Security security, @DefaultValue Bootstrap bootstrap) {

    public record Security(
            @NotBlank(message = "app.security.jwt-secret (environment variable JWT_SECRET) must be set")
            @Size(min = 32, message = "app.security.jwt-secret (environment variable JWT_SECRET) must be at least 32 characters")
            String jwtSecret,
            @NotNull Duration jwtExpiry) {
    }

    /** Optional first-admin account, created on startup when it does not exist yet. */
    public record Bootstrap(String adminEmail, String adminPassword, String adminName) {
    }
}
