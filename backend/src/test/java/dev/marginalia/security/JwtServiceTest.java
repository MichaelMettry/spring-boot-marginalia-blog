package dev.marginalia.security;

import dev.marginalia.config.AppProperties;
import dev.marginalia.domain.Role;
import dev.marginalia.domain.entities.User;
import dev.marginalia.support.TestUsers;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JwtServiceTest {

    private static final String SECRET = "unit-test-secret-unit-test-secret-1234";

    private JwtService serviceFor(String secret, Clock clock, Duration expiry) {
        AppProperties properties = new AppProperties(new AppProperties.Security(secret, expiry), null);
        return new JwtService(properties, clock);
    }

    private final User user = TestUsers.user("Ada Author", Role.EDITOR);

    @Test
    void aTokenRoundTripsTheUserId() {
        JwtService service = serviceFor(SECRET, Clock.systemUTC(), Duration.ofHours(1));

        String token = service.generate(user);

        assertThat(service.parseUserId(token)).isEqualTo(user.getId());
    }

    @Test
    void reportsTheConfiguredLifetimeInSeconds() {
        assertThat(serviceFor(SECRET, Clock.systemUTC(), Duration.ofHours(12)).expiresInSeconds()).isEqualTo(43_200L);
    }

    @Test
    void expiredTokensAreRejected() {
        Clock longAgo = Clock.fixed(Instant.parse("2020-01-01T00:00:00Z"), ZoneOffset.UTC);
        JwtService service = serviceFor(SECRET, longAgo, Duration.ofMinutes(1));

        String token = service.generate(user);

        assertThatThrownBy(() -> service.parseUserId(token)).isInstanceOf(ExpiredJwtException.class);
    }

    @Test
    void tokensSignedWithAnotherSecretAreRejected() {
        JwtService issuer = serviceFor("another-secret-another-secret-another-1", Clock.systemUTC(), Duration.ofHours(1));
        JwtService verifier = serviceFor(SECRET, Clock.systemUTC(), Duration.ofHours(1));

        String forged = issuer.generate(user);

        assertThatThrownBy(() -> verifier.parseUserId(forged)).isInstanceOf(JwtException.class);
    }

    @Test
    void tamperedTokensAreRejected() {
        JwtService service = serviceFor(SECRET, Clock.systemUTC(), Duration.ofHours(1));
        String token = service.generate(user);
        String[] parts = token.split("\\.");
        char[] payload = parts[1].toCharArray();
        payload[5] = payload[5] == 'a' ? 'b' : 'a';
        String tampered = parts[0] + "." + new String(payload) + "." + parts[2];

        assertThatThrownBy(() -> service.parseUserId(tampered)).isInstanceOf(JwtException.class);
    }

    @Test
    void garbageIsRejected() {
        JwtService service = serviceFor(SECRET, Clock.systemUTC(), Duration.ofHours(1));

        assertThatThrownBy(() -> service.parseUserId("not-a-jwt")).isInstanceOf(JwtException.class);
    }
}
