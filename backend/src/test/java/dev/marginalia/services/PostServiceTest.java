package dev.marginalia.services;

import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.Role;
import dev.marginalia.domain.Viewer;
import dev.marginalia.domain.WorkflowAction;
import dev.marginalia.domain.entities.Category;
import dev.marginalia.domain.entities.Post;
import dev.marginalia.domain.entities.PostEvent;
import dev.marginalia.domain.entities.User;
import dev.marginalia.dto.CreatePostRequest;
import dev.marginalia.dto.PostDto;
import dev.marginalia.dto.TransitionRequest;
import dev.marginalia.dto.UpdatePostRequest;
import dev.marginalia.exception.ConflictException;
import dev.marginalia.exception.ForbiddenOperationException;
import dev.marginalia.exception.ForbiddenTransitionException;
import dev.marginalia.exception.ResourceNotFoundException;
import dev.marginalia.mappers.PostMapper;
import dev.marginalia.repositories.CategoryRepository;
import dev.marginalia.repositories.PostEventRepository;
import dev.marginalia.repositories.PostRepository;
import dev.marginalia.repositories.TagRepository;
import dev.marginalia.repositories.UserRepository;
import dev.marginalia.support.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-10T10:00:00Z");

    @Mock PostRepository posts;
    @Mock PostEventRepository events;
    @Mock UserRepository users;
    @Mock CategoryRepository categories;
    @Mock TagRepository tags;

    private PostService service;

    private final User author = TestUsers.user("Ada Author", Role.AUTHOR);
    private final User stranger = TestUsers.user("Sam Stranger", Role.AUTHOR);
    private final User editor = TestUsers.user("Eve Editor", Role.EDITOR);

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);
        service = new PostService(posts, events, users, categories, tags, new PostMapper(), clock);
    }

    private static Viewer viewer(User user) {
        return new Viewer(user.getId(), user.getRole());
    }

    private Post post(PostStatus status) {
        Category category = new Category();
        category.setId(UUID.randomUUID());
        category.setName("Engineering");

        Post post = new Post();
        post.setId(UUID.randomUUID());
        post.setTitle("A title");
        post.setContent("<p>Some content that is long enough</p>");
        post.setStatus(status);
        post.setAuthor(author);
        post.setCategory(category);
        post.setTags(new HashSet<>());
        post.setReadingTime(1);
        post.setCreatedAt(NOW.minus(Duration.ofDays(1)));
        post.setUpdatedAt(NOW.minus(Duration.ofHours(1)));
        post.setVersion(3L);
        return post;
    }

    private Post stubLoad(Post post) {
        when(posts.findWithDetailsById(post.getId())).thenReturn(Optional.of(post));
        return post;
    }

    private void stubSave() {
        when(posts.saveAndFlush(any(Post.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void submittingADraftPutsItInReviewAndRecordsTheEvent() {
        Post post = stubLoad(post(PostStatus.DRAFT));
        when(users.getReferenceById(author.getId())).thenReturn(author);
        stubSave();

        PostDto result = service.transition(viewer(author), post.getId(),
                new TransitionRequest(WorkflowAction.SUBMIT, "  Ready for a look  ", null));

        assertThat(result.status()).isEqualTo(PostStatus.IN_REVIEW);
        ArgumentCaptor<PostEvent> saved = ArgumentCaptor.forClass(PostEvent.class);
        verify(events).save(saved.capture());
        PostEvent event = saved.getValue();
        assertThat(event.getAction()).isEqualTo(WorkflowAction.SUBMIT);
        assertThat(event.getFromStatus()).isEqualTo(PostStatus.DRAFT);
        assertThat(event.getToStatus()).isEqualTo(PostStatus.IN_REVIEW);
        assertThat(event.getComment()).isEqualTo("Ready for a look");
        assertThat(event.getActor()).isSameAs(author);
        assertThat(event.getCreatedAt()).isEqualTo(NOW);
    }

    @Test
    void approvingPublishesNowAndStampsThePublicationTime() {
        Post post = stubLoad(post(PostStatus.IN_REVIEW));
        when(users.getReferenceById(editor.getId())).thenReturn(editor);
        stubSave();

        PostDto result = service.transition(viewer(editor), post.getId(),
                new TransitionRequest(WorkflowAction.APPROVE, null, null));

        assertThat(result.status()).isEqualTo(PostStatus.PUBLISHED);
        assertThat(post.getPublishedAt()).isEqualTo(NOW);
        assertThat(post.getScheduledFor()).isNull();
    }

    @Test
    void approvingWithAFutureDateSchedulesInstead() {
        Post post = stubLoad(post(PostStatus.IN_REVIEW));
        when(users.getReferenceById(editor.getId())).thenReturn(editor);
        stubSave();
        Instant nextWeek = NOW.plus(Duration.ofDays(7));

        PostDto result = service.transition(viewer(editor), post.getId(),
                new TransitionRequest(WorkflowAction.APPROVE, null, nextWeek));

        assertThat(result.status()).isEqualTo(PostStatus.SCHEDULED);
        assertThat(post.getScheduledFor()).isEqualTo(nextWeek);
        assertThat(post.getPublishedAt()).isNull();
    }

    @Test
    void anAuthorCannotApproveTheirOwnPostAndNothingIsRecorded() {
        Post post = stubLoad(post(PostStatus.IN_REVIEW));

        assertThatThrownBy(() -> service.transition(viewer(author), post.getId(),
                new TransitionRequest(WorkflowAction.APPROVE, null, null)))
                .isInstanceOf(ForbiddenTransitionException.class);

        verify(events, never()).save(any(PostEvent.class));
        assertThat(post.getStatus()).isEqualTo(PostStatus.IN_REVIEW);
    }

    @Test
    void requestingChangesWithoutAnExplanationIsRejected() {
        Post post = stubLoad(post(PostStatus.IN_REVIEW));

        assertThatThrownBy(() -> service.transition(viewer(editor), post.getId(),
                new TransitionRequest(WorkflowAction.REQUEST_CHANGES, "   ", null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("explain");
    }

    @Test
    void draftsAreInvisibleToOtherAuthors() {
        Post post = stubLoad(post(PostStatus.DRAFT));

        assertThatThrownBy(() -> service.get(viewer(stranger), post.getId()))
                .isInstanceOf(ResourceNotFoundException.class);
        assertThatThrownBy(() -> service.transition(viewer(stranger), post.getId(),
                new TransitionRequest(WorkflowAction.SUBMIT, null, null)))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void publishedPostsAreVisibleToAnonymousVisitors() {
        Post post = stubLoad(post(PostStatus.PUBLISHED));

        PostDto result = service.get(Viewer.anonymous(), post.getId());

        assertThat(result.title()).isEqualTo("A title");
        assertThat(result.permissions().canEdit()).isFalse();
        assertThat(result.permissions().actions()).isEmpty();
    }

    @Test
    void theAuthorSeesWhichActionsAreOpenToThem() {
        Post post = stubLoad(post(PostStatus.DRAFT));

        PostDto result = service.get(viewer(author), post.getId());

        assertThat(result.permissions().canEdit()).isTrue();
        assertThat(result.permissions().canDelete()).isTrue();
        assertThat(result.permissions().actions()).containsExactly(WorkflowAction.SUBMIT);
    }

    @Test
    void aStaleVersionIsRejectedBeforeAnythingIsSaved() {
        Post post = stubLoad(post(PostStatus.DRAFT));
        UpdatePostRequest request = new UpdatePostRequest("New title", "<p>Fresh content for the post</p>",
                post.getCategory().getId(), Set.of(), 2L);

        assertThatThrownBy(() -> service.update(viewer(author), post.getId(), request))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("changed by someone else");

        verify(posts, never()).saveAndFlush(any(Post.class));
    }

    @Test
    void authorsCannotEditAPostThatIsInReview() {
        Post post = stubLoad(post(PostStatus.IN_REVIEW));
        UpdatePostRequest request = new UpdatePostRequest("New title", "<p>Fresh content for the post</p>",
                post.getCategory().getId(), Set.of(), 3L);

        assertThatThrownBy(() -> service.update(viewer(author), post.getId(), request))
                .isInstanceOf(ForbiddenOperationException.class);
    }

    @Test
    void authorsCannotDeletePublishedPosts() {
        Post post = stubLoad(post(PostStatus.PUBLISHED));

        assertThatThrownBy(() -> service.delete(viewer(author), post.getId()))
                .isInstanceOf(ForbiddenOperationException.class);

        verify(posts, never()).delete(any(Post.class));
    }

    @Test
    void newPostsStartAsDraftsAndTheirHtmlIsSanitized() {
        Category category = new Category();
        category.setId(UUID.randomUUID());
        category.setName("Engineering");
        when(users.findById(author.getId())).thenReturn(Optional.of(author));
        when(categories.findById(category.getId())).thenReturn(Optional.of(category));
        when(tags.findAllById(anyIterable())).thenReturn(List.of());
        stubSave();

        PostDto result = service.create(viewer(author), new CreatePostRequest(
                "  My first post  ", "<p>Hello <b onclick=\"x()\">world</b></p><script>alert(1)</script>",
                category.getId(), Set.of()));

        assertThat(result.status()).isEqualTo(PostStatus.DRAFT);
        assertThat(result.title()).isEqualTo("My first post");
        assertThat(result.content()).isEqualTo("<p>Hello <b>world</b></p>");
        assertThat(result.version()).isEqualTo(0L);
    }

    @Test
    void contentThatSanitizesToNothingIsRejected() {
        Category category = new Category();
        category.setId(UUID.randomUUID());
        when(users.findById(author.getId())).thenReturn(Optional.of(author));

        assertThatThrownBy(() -> service.create(viewer(author), new CreatePostRequest(
                "A title", "<script>alert(1)</script>", category.getId(), Set.of())))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("some text");
    }

    @Test
    void theSchedulerPublishesDuePostsAsTheSystem() {
        Post due = post(PostStatus.SCHEDULED);
        due.setScheduledFor(NOW.minus(Duration.ofMinutes(1)));
        when(posts.findByStatusAndScheduledForLessThanEqual(PostStatus.SCHEDULED, NOW)).thenReturn(List.of(due));

        int published = service.publishDueScheduledPosts();

        assertThat(published).isEqualTo(1);
        assertThat(due.getStatus()).isEqualTo(PostStatus.PUBLISHED);
        assertThat(due.getPublishedAt()).isEqualTo(NOW);
        assertThat(due.getScheduledFor()).isNull();
        ArgumentCaptor<PostEvent> saved = ArgumentCaptor.forClass(PostEvent.class);
        verify(events).save(saved.capture());
        assertThat(saved.getValue().getActor()).isNull();
        assertThat(saved.getValue().getToStatus()).isEqualTo(PostStatus.PUBLISHED);
    }
}
