package dev.marginalia.services;

import dev.marginalia.domain.PostAccessPolicy;
import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.PostWorkflow;
import dev.marginalia.domain.Viewer;
import dev.marginalia.domain.WorkflowAction;
import dev.marginalia.domain.entities.Post;
import dev.marginalia.domain.entities.PostEvent;
import dev.marginalia.domain.entities.Tag;
import dev.marginalia.domain.entities.User;
import dev.marginalia.dto.CreatePostRequest;
import dev.marginalia.dto.PageResponse;
import dev.marginalia.dto.PostDto;
import dev.marginalia.dto.PostEventDto;
import dev.marginalia.dto.PostSummaryDto;
import dev.marginalia.dto.TransitionRequest;
import dev.marginalia.dto.UpdatePostRequest;
import dev.marginalia.exception.ConflictException;
import dev.marginalia.exception.ForbiddenOperationException;
import dev.marginalia.exception.ResourceNotFoundException;
import dev.marginalia.mappers.PostMapper;
import dev.marginalia.repositories.CategoryRepository;
import dev.marginalia.repositories.PostEventRepository;
import dev.marginalia.repositories.PostRepository;
import dev.marginalia.repositories.PostSpecifications;
import dev.marginalia.repositories.TagRepository;
import dev.marginalia.repositories.UserRepository;
import dev.marginalia.util.HtmlSanitizer;
import dev.marginalia.util.SortSpec;
import dev.marginalia.util.TextUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Everything about posts: listing, editing and the editorial workflow. Rules about who may do what live in
 * {@link PostAccessPolicy} and {@link PostWorkflow}; this class applies them and persists the result.
 */
@Service
public class PostService {

    private static final int MAX_PAGE_SIZE = 50;
    private static final Set<String> SORTABLE = Set.of("createdAt", "updatedAt", "publishedAt", "title");

    private final PostRepository posts;
    private final PostEventRepository events;
    private final UserRepository users;
    private final CategoryRepository categories;
    private final TagRepository tags;
    private final PostMapper mapper;
    private final Clock clock;

    public PostService(PostRepository posts, PostEventRepository events, UserRepository users,
                       CategoryRepository categories, TagRepository tags, PostMapper mapper, Clock clock) {
        this.posts = posts;
        this.events = events;
        this.users = users;
        this.categories = categories;
        this.tags = tags;
        this.mapper = mapper;
        this.clock = clock;
    }

    // ---------------------------------------------------------------- listings

    @Transactional(readOnly = true)
    public PageResponse<PostSummaryDto> listPublished(UUID categoryId, UUID tagId, int page, int size, String sort) {
        SortSpec sortSpec = SortSpec.parse(sort, SORTABLE, new SortSpec("publishedAt", false));
        Specification<Post> filter = Specification.where(PostSpecifications.hasStatus(PostStatus.PUBLISHED));
        if (categoryId != null) {
            filter = filter.and(PostSpecifications.inCategory(categoryId));
        }
        if (tagId != null) {
            filter = filter.and(PostSpecifications.hasTag(tagId));
        }
        return toPage(posts.findAll(filter, pageable(page, size, sortSpec)));
    }

    @Transactional(readOnly = true)
    public PageResponse<PostSummaryDto> listMine(Viewer viewer, List<PostStatus> statuses, int page, int size) {
        Specification<Post> filter = Specification.where(PostSpecifications.writtenBy(viewer.id()));
        if (statuses != null && !statuses.isEmpty()) {
            filter = filter.and(PostSpecifications.hasStatusIn(statuses));
        }
        return toPage(posts.findAll(filter, pageable(page, size, new SortSpec("updatedAt", false))));
    }

    /** Oldest submission first, so nothing waits forever. */
    @Transactional(readOnly = true)
    public PageResponse<PostSummaryDto> reviewQueue(int page, int size) {
        Specification<Post> filter = Specification.where(PostSpecifications.hasStatus(PostStatus.IN_REVIEW));
        return toPage(posts.findAll(filter, pageable(page, size, new SortSpec("updatedAt", true))));
    }

    // ---------------------------------------------------------------- single post

    @Transactional(readOnly = true)
    public PostDto get(Viewer viewer, UUID id) {
        return mapper.toDetail(loadVisible(viewer, id), viewer);
    }

    @Transactional
    public PostDto create(Viewer viewer, CreatePostRequest request) {
        User author = users.findById(viewer.id()).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        Post post = new Post();
        post.setAuthor(author);
        post.setStatus(PostStatus.DRAFT);
        Instant now = clock.instant();
        post.setCreatedAt(now);
        post.setUpdatedAt(now);
        applyContent(post, request.title(), request.content(), request.categoryId(), request.tagIds());
        return mapper.toDetail(posts.saveAndFlush(post), viewer);
    }

    @Transactional
    public PostDto update(Viewer viewer, UUID id, UpdatePostRequest request) {
        Post post = loadVisible(viewer, id);
        if (!PostAccessPolicy.canEditContent(viewer, post.getStatus(), post.getAuthor().getId())) {
            throw new ForbiddenOperationException("You cannot edit this post in its current state");
        }
        if (!Objects.equals(request.version(), post.getVersion())) {
            throw new ConflictException("This post was changed by someone else. Reload it and try again.");
        }
        applyContent(post, request.title(), request.content(), request.categoryId(), request.tagIds());
        return mapper.toDetail(posts.saveAndFlush(post), viewer);
    }

    @Transactional
    public void delete(Viewer viewer, UUID id) {
        Post post = loadVisible(viewer, id);
        if (!PostAccessPolicy.canDelete(viewer, post.getStatus(), post.getAuthor().getId())) {
            throw new ForbiddenOperationException("You cannot delete this post");
        }
        posts.delete(post);
    }

    // ---------------------------------------------------------------- workflow

    @Transactional
    public PostDto transition(Viewer viewer, UUID id, TransitionRequest request) {
        Post post = loadVisible(viewer, id);
        WorkflowAction action = request.action();
        String comment = blankToNull(request.comment());
        if (action.requiresComment() && comment == null) {
            throw new IllegalArgumentException("Please explain what needs to change");
        }

        Instant now = clock.instant();
        PostStatus from = post.getStatus();
        PostStatus to = PostWorkflow.resolve(from, action, viewer, post.getAuthor().getId(), request.publishAt(), now);

        post.setStatus(to);
        if (to == PostStatus.PUBLISHED) {
            post.setPublishedAt(now);
            post.setScheduledFor(null);
        } else if (to == PostStatus.SCHEDULED) {
            post.setScheduledFor(request.publishAt());
        } else {
            post.setScheduledFor(null);
        }

        recordEvent(post, users.getReferenceById(viewer.id()), action, from, to, comment, now);
        return mapper.toDetail(posts.saveAndFlush(post), viewer);
    }

    @Transactional(readOnly = true)
    public List<PostEventDto> events(Viewer viewer, UUID id) {
        Post post = loadVisible(viewer, id);
        if (!PostAccessPolicy.canViewActivity(viewer, post.getAuthor().getId())) {
            throw new ForbiddenOperationException("You cannot see the review history of this post");
        }
        return events.findByPostIdOrderByCreatedAtAsc(id).stream().map(mapper::toEvent).toList();
    }

    /** Called by the scheduler: publishes every scheduled post whose time has come. */
    @Transactional
    public int publishDueScheduledPosts() {
        Instant now = clock.instant();
        List<Post> due = posts.findByStatusAndScheduledForLessThanEqual(PostStatus.SCHEDULED, now);
        for (Post post : due) {
            post.setStatus(PostStatus.PUBLISHED);
            post.setPublishedAt(now);
            post.setScheduledFor(null);
            recordEvent(post, null, WorkflowAction.PUBLISH, PostStatus.SCHEDULED, PostStatus.PUBLISHED,
                    "Published automatically at the scheduled time", now);
        }
        return due.size();
    }

    // ---------------------------------------------------------------- helpers

    /** A post the viewer may not see looks exactly like a post that does not exist. */
    private Post loadVisible(Viewer viewer, UUID id) {
        Post post = posts.findWithDetailsById(id).orElseThrow(() -> new ResourceNotFoundException("Post not found"));
        if (!PostAccessPolicy.canView(viewer, post.getStatus(), post.getAuthor().getId())) {
            throw new ResourceNotFoundException("Post not found");
        }
        return post;
    }

    private void applyContent(Post post, String title, String content, UUID categoryId, Set<UUID> tagIds) {
        String cleanContent = HtmlSanitizer.clean(content);
        if (TextUtils.plainText(cleanContent).isEmpty()) {
            throw new IllegalArgumentException("Content must contain some text");
        }
        post.setTitle(title.trim());
        post.setContent(cleanContent);
        post.setReadingTime(TextUtils.readingTimeMinutes(cleanContent));
        post.setCategory(categories.findById(categoryId)
                .orElseThrow(() -> new IllegalArgumentException("That category does not exist")));
        List<Tag> found = tags.findAllById(tagIds);
        if (found.size() != tagIds.size()) {
            throw new IllegalArgumentException("One or more tags do not exist");
        }
        post.setTags(new HashSet<>(found));
    }

    private void recordEvent(Post post, User actor, WorkflowAction action, PostStatus from, PostStatus to,
                             String comment, Instant at) {
        PostEvent event = new PostEvent();
        event.setPost(post);
        event.setActor(actor);
        event.setAction(action);
        event.setFromStatus(from);
        event.setToStatus(to);
        event.setComment(comment);
        event.setCreatedAt(at);
        events.save(event);
    }

    private PageResponse<PostSummaryDto> toPage(Page<Post> result) {
        List<PostSummaryDto> content = result.getContent().stream().map(mapper::toSummary).toList();
        return new PageResponse<>(content, result.getNumber(), result.getSize(), result.getTotalElements(),
                result.getTotalPages());
    }

    /** The id tie-breaker keeps page boundaries stable when many posts share a timestamp. */
    private static Pageable pageable(int page, int size, SortSpec sort) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        Sort.Direction direction = sort.ascending() ? Sort.Direction.ASC : Sort.Direction.DESC;
        Sort order = Sort.by(direction, sort.property()).and(Sort.by(Sort.Direction.ASC, "id"));
        return PageRequest.of(safePage, safeSize, order);
    }

    private static String blankToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
