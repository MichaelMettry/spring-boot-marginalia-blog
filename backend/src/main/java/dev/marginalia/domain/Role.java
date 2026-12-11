package dev.marginalia.domain;

/** Account roles, from least to most privileged. */
public enum Role {
    /** Can write posts and submit them for review. */
    AUTHOR,
    /** Can additionally review, approve and publish. */
    EDITOR,
    /** Can additionally manage users and delete any content. */
    ADMIN;

    /** Editors and admins take part in the editorial process. */
    public boolean isEditorial() {
        return this == EDITOR || this == ADMIN;
    }
}
