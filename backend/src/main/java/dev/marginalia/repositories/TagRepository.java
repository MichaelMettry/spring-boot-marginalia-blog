package dev.marginalia.repositories;

import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.entities.Tag;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface TagRepository extends JpaRepository<Tag, UUID> {

    List<Tag> findByNameIn(Collection<String> names);

    @Query("""
            select t.id as id, t.name as name, count(p) as postCount
            from Tag t
            left join t.posts p on p.status = :status
            group by t.id, t.name
            order by t.name
            """)
    List<CountView> findAllWithCounts(@Param("status") PostStatus status);
}
