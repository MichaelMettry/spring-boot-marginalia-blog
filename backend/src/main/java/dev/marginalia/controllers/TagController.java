package dev.marginalia.controllers;

import dev.marginalia.dto.CreateTagsRequest;
import dev.marginalia.dto.TagDto;
import dev.marginalia.services.TagService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/tags")
public class TagController {

    private final TagService tagService;

    public TagController(TagService tagService) {
        this.tagService = tagService;
    }

    @GetMapping
    public List<TagDto> list() {
        return tagService.list();
    }

    /** Any signed-in author may add tags while writing; removing them is an editorial decision. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public List<TagDto> create(@Valid @RequestBody CreateTagsRequest request) {
        return tagService.createAll(request.names());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMIN')")
    public void delete(@PathVariable UUID id) {
        tagService.delete(id);
    }
}
