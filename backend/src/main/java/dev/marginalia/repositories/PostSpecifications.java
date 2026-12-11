package dev.marginalia.repositories;

import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.entities.Post;
import org.springframework.data.jpa.domain.Specification;

import java.util.Collection;
import java.util.UUID;

/** Small building blocks for post listings; combine them with {@code and(...)}. */
public final class PostSpecifications {

    private PostSpecifications() {
    }

    public static Specification<Post> hasStatus(PostStatus status) {
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    public static Specification<Post> hasStatusIn(Collection<PostStatus> statuses) {
        return (root, query, cb) -> root.get("status").in(statuses);
    }

    public static Specification<Post> inCategory(UUID categoryId) {
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Post> hasTag(UUID tagId) {
        return (root, query, cb) -> cb.equal(root.join("tags").get("id"), tagId);
    }

    public static Specification<Post> writtenBy(UUID authorId) {
        return (root, query, cb) -> cb.equal(root.get("author").get("id"), authorId);
    }
}
