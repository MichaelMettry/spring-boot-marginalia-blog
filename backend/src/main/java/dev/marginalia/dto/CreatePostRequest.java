package dev.marginalia.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public record CreatePostRequest(
        @NotBlank @Size(min = 3, max = 200, message = "Title must be between {min} and {max} characters") String title,
        @NotBlank @Size(min = 10, max = 50_000, message = "Content must be between {min} and {max} characters") String content,
        @NotNull UUID categoryId,
        @Size(max = 10, message = "A post can have at most {max} tags") Set<UUID> tagIds) {

    public CreatePostRequest {
        tagIds = tagIds == null
                ? Set.of()
                : tagIds.stream().filter(Objects::nonNull).collect(Collectors.toUnmodifiableSet());
    }
}
