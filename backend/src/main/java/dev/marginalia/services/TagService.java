package dev.marginalia.services;

import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.entities.Tag;
import dev.marginalia.dto.TagDto;
import dev.marginalia.exception.ConflictException;
import dev.marginalia.exception.ResourceNotFoundException;
import dev.marginalia.repositories.PostRepository;
import dev.marginalia.repositories.TagRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TagService {

    private final TagRepository tags;
    private final PostRepository posts;

    public TagService(TagRepository tags, PostRepository posts) {
        this.tags = tags;
        this.posts = posts;
    }

    @Transactional(readOnly = true)
    public List<TagDto> list() {
        return tags.findAllWithCounts(PostStatus.PUBLISHED).stream()
                .map(view -> new TagDto(view.getId(), view.getName(), view.getPostCount()))
                .toList();
    }

    /** Tags are stored lower-case, so "Spring" and "spring" are the same tag. Existing tags are reused. */
    @Transactional
    public List<TagDto> createAll(Set<String> names) {
        Set<String> normalized = names.stream()
                .map(TagService::normalize)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<String, Tag> existing = tags.findByNameIn(normalized).stream()
                .collect(Collectors.toMap(Tag::getName, Function.identity()));
        List<Tag> result = new ArrayList<>();
        for (String name : normalized) {
            Tag tag = existing.get(name);
            if (tag == null) {
                Tag created = new Tag();
                created.setName(name);
                tag = tags.save(created);
            }
            result.add(tag);
        }
        return result.stream().map(tag -> new TagDto(tag.getId(), tag.getName(), 0)).toList();
    }

    @Transactional
    public void delete(UUID id) {
        Tag tag = tags.findById(id).orElseThrow(() -> new ResourceNotFoundException("Tag not found"));
        if (posts.countByTagId(id) > 0) {
            throw new ConflictException("Tag is still used by posts and cannot be deleted");
        }
        tags.delete(tag);
    }

    private static String normalize(String name) {
        return name.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
