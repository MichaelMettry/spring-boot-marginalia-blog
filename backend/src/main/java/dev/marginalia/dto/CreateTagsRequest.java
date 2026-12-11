package dev.marginalia.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record CreateTagsRequest(
        @NotEmpty
        @Size(max = 10, message = "You can create at most {max} tags at a time")
        Set<@Size(min = 2, max = 30, message = "Tag names must be between {min} and {max} characters")
        @Pattern(regexp = "^[\\w\\s-]+$", message = "Tag names can only contain letters, numbers, spaces and hyphens")
                String> names) {
}
