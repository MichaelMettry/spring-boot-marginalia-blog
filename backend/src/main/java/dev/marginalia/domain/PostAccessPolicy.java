package dev.marginalia.domain;

import java.util.UUID;

/** Who may see, change or delete a post. Pure functions so every rule has a one-line unit test. */
public final class PostAccessPolicy {

    private PostAccessPolicy() {
    }

    /** Published posts are public; everything else is visible to its author and to the editorial team. */
    public static boolean canView(Viewer viewer, PostStatus status, UUID authorId) {
        if (status == PostStatus.PUBLISHED) {
            return true;
        }
        return canViewActivity(viewer, authorId);
    }

    /** The review history (who approved, what was asked to change) is not public. */
    public static boolean canViewActivity(Viewer viewer, UUID authorId) {
        return !viewer.isAnonymous() && (viewer.owns(authorId) || viewer.isEditorial());
    }

    /**
     * Authors may edit their own work until it goes into review. The editorial team may edit their own posts
     * (until archived) and copy-edit other people's posts that are in review, scheduled or live.
     */
    public static boolean canEditContent(Viewer viewer, PostStatus status, UUID authorId) {
        if (viewer.isAnonymous() || status == PostStatus.ARCHIVED) {
            return false;
        }
        boolean owner = viewer.owns(authorId);
        if (viewer.isEditorial()) {
            return owner
                    || status == PostStatus.IN_REVIEW
                    || status == PostStatus.SCHEDULED
                    || status == PostStatus.PUBLISHED;
        }
        return owner && status.isAuthorEditable();
    }

    /** Authors can delete their own unpublished work; admins can delete anything; editors can clear the archive. */
    public static boolean canDelete(Viewer viewer, PostStatus status, UUID authorId) {
        if (viewer.isAnonymous()) {
            return false;
        }
        if (viewer.role() == Role.ADMIN) {
            return true;
        }
        if (viewer.owns(authorId) && status.isAuthorEditable()) {
            return true;
        }
        return viewer.role() == Role.EDITOR && status == PostStatus.ARCHIVED;
    }
}
