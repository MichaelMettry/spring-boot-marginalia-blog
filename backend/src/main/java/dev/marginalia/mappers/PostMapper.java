package dev.marginalia.mappers;

import dev.marginalia.domain.PostAccessPolicy;
import dev.marginalia.domain.PostWorkflow;
import dev.marginalia.domain.Viewer;
import dev.marginalia.domain.entities.Category;
import dev.marginalia.domain.entities.Post;
import dev.marginalia.domain.entities.PostEvent;
import dev.marginalia.domain.entities.Tag;
import dev.marginalia.domain.entities.User;
import dev.marginalia.dto.AuthorDto;
import dev.marginalia.dto.PermissionsDto;
import dev.marginalia.dto.PostDto;
import dev.marginalia.dto.PostEventDto;
import dev.marginalia.dto.PostSummaryDto;
import dev.marginalia.dto.RefDto;
import dev.marginalia.util.TextUtils;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Entity to DTO mapping. It touches lazy associations, so it must be called inside the service's transaction
 * (open-in-view is switched off).
 */
@Component
public class PostMapper {

    private static final int EXCERPT_LENGTH = 220;

    public PostSummaryDto toSummary(Post post) {
        return new PostSummaryDto(
                post.getId(),
                post.getTitle(),
                TextUtils.excerpt(post.getContent(), EXCERPT_LENGTH),
                post.getStatus(),
                post.getReadingTime(),
                toAuthor(post.getAuthor()),
                toRef(post.getCategory()),
                toTags(post),
                post.getCreatedAt(),
                post.getPublishedAt());
    }

    public PostDto toDetail(Post post, Viewer viewer) {
        UUID authorId = post.getAuthor().getId();
        PermissionsDto permissions = new PermissionsDto(
                PostAccessPolicy.canEditContent(viewer, post.getStatus(), authorId),
                PostAccessPolicy.canDelete(viewer, post.getStatus(), authorId),
                PostAccessPolicy.canViewActivity(viewer, authorId),
                PostWorkflow.allowedActions(post.getStatus(), viewer, authorId).stream().sorted().toList());
        return new PostDto(
                post.getId(),
                post.getTitle(),
                post.getContent(),
                post.getStatus(),
                post.getReadingTime(),
                toAuthor(post.getAuthor()),
                toRef(post.getCategory()),
                toTags(post),
                post.getCreatedAt(),
                post.getUpdatedAt(),
                post.getPublishedAt(),
                post.getScheduledFor(),
                post.getVersion() == null ? 0L : post.getVersion(),
                permissions);
    }

    public PostEventDto toEvent(PostEvent event) {
        return new PostEventDto(
                event.getId(),
                event.getAction(),
                event.getFromStatus(),
                event.getToStatus(),
                event.getActor() == null ? null : toAuthor(event.getActor()),
                event.getComment(),
                event.getCreatedAt());
    }

    private AuthorDto toAuthor(User user) {
        return new AuthorDto(user.getId(), user.getName());
    }

    private RefDto toRef(Category category) {
        return new RefDto(category.getId(), category.getName());
    }

    private List<RefDto> toTags(Post post) {
        return post.getTags().stream()
                .map((Tag tag) -> new RefDto(tag.getId(), tag.getName()))
                .sorted(Comparator.comparing(RefDto::name))
                .toList();
    }
}
