package dev.marginalia.services;

import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.entities.Category;
import dev.marginalia.dto.CategoryDto;
import dev.marginalia.exception.ConflictException;
import dev.marginalia.exception.ResourceNotFoundException;
import dev.marginalia.repositories.CategoryRepository;
import dev.marginalia.repositories.PostRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class CategoryService {

    private final CategoryRepository categories;
    private final PostRepository posts;

    public CategoryService(CategoryRepository categories, PostRepository posts) {
        this.categories = categories;
        this.posts = posts;
    }

    @Transactional(readOnly = true)
    public List<CategoryDto> list() {
        return categories.findAllWithCounts(PostStatus.PUBLISHED).stream()
                .map(view -> new CategoryDto(view.getId(), view.getName(), view.getPostCount()))
                .toList();
    }

    @Transactional
    public CategoryDto create(String name) {
        String normalized = name.trim().replaceAll("\\s+", " ");
        if (categories.existsByNameIgnoreCase(normalized)) {
            throw new ConflictException("Category already exists: " + normalized);
        }
        Category category = new Category();
        category.setName(normalized);
        Category saved = categories.save(category);
        return new CategoryDto(saved.getId(), saved.getName(), 0);
    }

    @Transactional
    public void delete(UUID id) {
        Category category = categories.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category not found"));
        if (posts.existsByCategoryId(id)) {
            throw new ConflictException("Category still has posts and cannot be deleted");
        }
        categories.delete(category);
    }
}
