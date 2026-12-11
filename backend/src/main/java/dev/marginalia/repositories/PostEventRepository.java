package dev.marginalia.repositories;

import dev.marginalia.domain.entities.PostEvent;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PostEventRepository extends JpaRepository<PostEvent, UUID> {

    @EntityGraph(attributePaths = {"actor"})
    List<PostEvent> findByPostIdOrderByCreatedAtAsc(UUID postId);
}
