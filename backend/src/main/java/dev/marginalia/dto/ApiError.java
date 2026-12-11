package dev.marginalia.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/** Every error the API returns has this shape; {@code errors} is only present for field validation problems. */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiError(int status, String message, List<FieldIssue> errors) {

    public record FieldIssue(String field, String message) {
    }

    public static ApiError of(int status, String message) {
        return new ApiError(status, message, null);
    }
}
