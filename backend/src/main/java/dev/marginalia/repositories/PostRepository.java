package dev.marginalia.repositories;

import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.entities.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PostRepository extends JpaRepository<Post, UUID>, JpaSpecificationExecutor<Post> {

    /**
     * Listing query. Author and category are fetched with the posts; tags are batch-loaded
     * (hibernate.default_batch_fetch_size) so a page of posts costs a handful of queries, not one per row.
     */
    @Override
    @EntityGraph(attributePaths = {"author", "category"})
    Page<Post> findAll(Specification<Post> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"author", "category", "tags"})
    Optional<Post> findWithDetailsById(UUID id);

    boolean existsByCategoryId(UUID categoryId);

    @Query("select count(p) from Post p join p.tags t where t.id = :tagId")
    long countByTagId(@Param("tagId") UUID tagId);

    List<Post> findByStatusAndScheduledForLessThanEqual(PostStatus status, Instant cutoff);
}
