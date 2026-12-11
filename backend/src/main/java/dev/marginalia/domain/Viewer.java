package dev.marginalia.domain;

import java.util.UUID;

/** Who is asking: an anonymous visitor, or a signed-in user with a role. */
public record Viewer(UUID id, Role role) {

    private static final Viewer ANONYMOUS = new Viewer(null, null);

    public static Viewer anonymous() {
        return ANONYMOUS;
    }

    public boolean isAnonymous() {
        return id == null;
    }

    public boolean isEditorial() {
        return role != null && role.isEditorial();
    }

    public boolean owns(UUID authorId) {
        return id != null && id.equals(authorId);
    }
}
