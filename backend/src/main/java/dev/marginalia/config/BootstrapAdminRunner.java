package dev.marginalia.config;

import dev.marginalia.domain.Role;
import dev.marginalia.domain.entities.User;
import dev.marginalia.repositories.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Creates the first admin from configuration so a fresh deployment is usable without touching the database.
 * It never changes an account that already exists.
 */
@Component
public class BootstrapAdminRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BootstrapAdminRunner.class);

    private final AppProperties properties;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;

    public BootstrapAdminRunner(AppProperties properties, UserRepository users, PasswordEncoder passwordEncoder) {
        this.properties = properties;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(ApplicationArguments args) {
        AppProperties.Bootstrap config = properties.bootstrap();
        if (config == null || isBlank(config.adminEmail()) || isBlank(config.adminPassword())) {
            log.info("No bootstrap admin configured (set ADMIN_EMAIL and ADMIN_PASSWORD to create one)");
            return;
        }
        String email = config.adminEmail().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            return;
        }
        User admin = new User();
        admin.setEmail(email);
        admin.setName(isBlank(config.adminName()) ? "Administrator" : config.adminName().trim());
        admin.setPassword(passwordEncoder.encode(config.adminPassword()));
        admin.setRole(Role.ADMIN);
        users.save(admin);
        log.info("Created bootstrap admin account {}", email);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
