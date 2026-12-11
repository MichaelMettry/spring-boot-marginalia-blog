package dev.marginalia.repositories;

import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.entities.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface CategoryRepository extends JpaRepository<Category, UUID> {

    boolean existsByNameIgnoreCase(String name);

    /** One grouped query instead of loading every post just to count them. Categories without posts are kept. */
    @Query("""
            select c.id as id, c.name as name, count(p) as postCount
            from Category c
            left join c.posts p on p.status = :status
            group by c.id, c.name
            order by c.name
            """)
    List<CountView> findAllWithCounts(@Param("status") PostStatus status);
}
