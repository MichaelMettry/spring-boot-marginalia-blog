package dev.marginalia.support;

import dev.marginalia.domain.Role;
import dev.marginalia.domain.entities.User;
import dev.marginalia.security.AppUserDetails;

import java.util.Locale;
import java.util.UUID;

/** Builders for users and principals so tests read as "an editor does X" rather than as setup code. */
public final class TestUsers {

    private TestUsers() {
    }

    public static User user(String name, Role role) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setName(name);
        user.setEmail(name.toLowerCase(Locale.ROOT).replace(' ', '.') + "@test.dev");
        user.setPassword("{noop}unused");
        user.setRole(role);
        return user;
    }

    public static AppUserDetails principal(Role role) {
        return new AppUserDetails(user(role.name().toLowerCase(Locale.ROOT), role));
    }
}
