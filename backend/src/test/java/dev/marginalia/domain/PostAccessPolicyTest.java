package dev.marginalia.domain;

import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PostAccessPolicyTest {

    private static final UUID AUTHOR_ID = UUID.randomUUID();

    private final Viewer anonymous = Viewer.anonymous();
    private final Viewer owner = new Viewer(AUTHOR_ID, Role.AUTHOR);
    private final Viewer otherAuthor = new Viewer(UUID.randomUUID(), Role.AUTHOR);
    private final Viewer editor = new Viewer(UUID.randomUUID(), Role.EDITOR);
    private final Viewer admin = new Viewer(UUID.randomUUID(), Role.ADMIN);
    private final Viewer ownerWhoIsEditor = new Viewer(AUTHOR_ID, Role.EDITOR);

    @Test
    void publishedPostsArePublic() {
        assertThat(PostAccessPolicy.canView(anonymous, PostStatus.PUBLISHED, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canView(otherAuthor, PostStatus.PUBLISHED, AUTHOR_ID)).isTrue();
    }

    @Test
    void everythingElseIsHiddenFromStrangers() {
        for (PostStatus status : PostStatus.values()) {
            if (status == PostStatus.PUBLISHED) {
                continue;
            }
            assertThat(PostAccessPolicy.canView(anonymous, status, AUTHOR_ID)).as("anonymous sees %s", status).isFalse();
            assertThat(PostAccessPolicy.canView(otherAuthor, status, AUTHOR_ID)).as("stranger sees %s", status).isFalse();
        }
    }

    @Test
    void authorsAndEditorialStaffSeeUnpublishedPosts() {
        for (PostStatus status : PostStatus.values()) {
            assertThat(PostAccessPolicy.canView(owner, status, AUTHOR_ID)).isTrue();
            assertThat(PostAccessPolicy.canView(editor, status, AUTHOR_ID)).isTrue();
            assertThat(PostAccessPolicy.canView(admin, status, AUTHOR_ID)).isTrue();
        }
    }

    @Test
    void reviewActivityIsNotPublic() {
        assertThat(PostAccessPolicy.canViewActivity(anonymous, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canViewActivity(otherAuthor, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canViewActivity(owner, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canViewActivity(editor, AUTHOR_ID)).isTrue();
    }

    @Test
    void authorsEditOnlyTheirOwnWorkBeforeItIsInReview() {
        assertThat(PostAccessPolicy.canEditContent(owner, PostStatus.DRAFT, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canEditContent(owner, PostStatus.CHANGES_REQUESTED, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canEditContent(owner, PostStatus.IN_REVIEW, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canEditContent(owner, PostStatus.SCHEDULED, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canEditContent(owner, PostStatus.PUBLISHED, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canEditContent(owner, PostStatus.ARCHIVED, AUTHOR_ID)).isFalse();
    }

    @Test
    void otherAuthorsNeverEdit() {
        for (PostStatus status : PostStatus.values()) {
            assertThat(PostAccessPolicy.canEditContent(otherAuthor, status, AUTHOR_ID)).as("stranger edits %s", status).isFalse();
            assertThat(PostAccessPolicy.canEditContent(anonymous, status, AUTHOR_ID)).as("anonymous edits %s", status).isFalse();
        }
    }

    @Test
    void editorsCopyEditOthersPostsOnlyOnceTheyAreInTheEditorialPipeline() {
        assertThat(PostAccessPolicy.canEditContent(editor, PostStatus.IN_REVIEW, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canEditContent(editor, PostStatus.SCHEDULED, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canEditContent(editor, PostStatus.PUBLISHED, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canEditContent(editor, PostStatus.DRAFT, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canEditContent(editor, PostStatus.CHANGES_REQUESTED, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canEditContent(editor, PostStatus.ARCHIVED, AUTHOR_ID)).isFalse();
    }

    @Test
    void editorsEditTheirOwnPostsUntilTheyAreArchived() {
        assertThat(PostAccessPolicy.canEditContent(ownerWhoIsEditor, PostStatus.DRAFT, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canEditContent(ownerWhoIsEditor, PostStatus.PUBLISHED, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canEditContent(ownerWhoIsEditor, PostStatus.ARCHIVED, AUTHOR_ID)).isFalse();
    }

    @Test
    void authorsDeleteOnlyUnpublishedWorkOfTheirOwn() {
        assertThat(PostAccessPolicy.canDelete(owner, PostStatus.DRAFT, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canDelete(owner, PostStatus.CHANGES_REQUESTED, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canDelete(owner, PostStatus.IN_REVIEW, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canDelete(owner, PostStatus.PUBLISHED, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canDelete(otherAuthor, PostStatus.DRAFT, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canDelete(anonymous, PostStatus.DRAFT, AUTHOR_ID)).isFalse();
    }

    @Test
    void adminsDeleteAnythingAndEditorsClearTheArchive() {
        for (PostStatus status : PostStatus.values()) {
            assertThat(PostAccessPolicy.canDelete(admin, status, AUTHOR_ID)).isTrue();
        }
        assertThat(PostAccessPolicy.canDelete(editor, PostStatus.ARCHIVED, AUTHOR_ID)).isTrue();
        assertThat(PostAccessPolicy.canDelete(editor, PostStatus.PUBLISHED, AUTHOR_ID)).isFalse();
        assertThat(PostAccessPolicy.canDelete(editor, PostStatus.DRAFT, AUTHOR_ID)).isFalse();
    }
}
