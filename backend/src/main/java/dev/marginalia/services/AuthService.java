package dev.marginalia.services;

import dev.marginalia.domain.Role;
import dev.marginalia.domain.entities.User;
import dev.marginalia.dto.AuthResponse;
import dev.marginalia.dto.LoginRequest;
import dev.marginalia.dto.RegisterRequest;
import dev.marginalia.exception.ConflictException;
import dev.marginalia.exception.TooManyAttemptsException;
import dev.marginalia.repositories.UserRepository;
import dev.marginalia.security.AppUserDetails;
import dev.marginalia.security.JwtService;
import dev.marginalia.security.LoginAttemptLimiter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);
    private static final String EMAIL_TAKEN = "An account with this email already exists";

    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final LoginAttemptLimiter limiter;

    public AuthService(UserRepository users, PasswordEncoder passwordEncoder, AuthenticationManager authenticationManager,
                       JwtService jwtService, LoginAttemptLimiter limiter) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.limiter = limiter;
    }

    /** Self-service sign-up always creates an AUTHOR; only an admin can grant more. */
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = normalizeEmail(request.email());
        if (users.existsByEmail(email)) {
            throw new ConflictException(EMAIL_TAKEN);
        }
        User user = new User();
        user.setEmail(email);
        user.setName(request.name().trim());
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(Role.AUTHOR);
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Two sign-ups with the same email raced past the check above; the unique constraint caught it.
            throw new ConflictException(EMAIL_TAKEN);
        }
        log.info("Registered new author {}", user.getId());
        return respond(user);
    }

    public AuthResponse login(LoginRequest request, String clientAddress) {
        String email = normalizeEmail(request.email());
        String key = email + "|" + clientAddress;
        if (limiter.isBlocked(key)) {
            throw new TooManyAttemptsException(Math.max(1, limiter.retryAfter(key).toSeconds()));
        }
        try {
            Authentication authentication = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, request.password()));
            limiter.reset(key);
            AppUserDetails principal = (AppUserDetails) authentication.getPrincipal();
            return respond(principal.getUser());
        } catch (AuthenticationException e) {
            limiter.recordFailure(key);
            throw e;
        }
    }

    private AuthResponse respond(User user) {
        return new AuthResponse(jwtService.generate(user), jwtService.expiresInSeconds(), UserService.toDto(user));
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
