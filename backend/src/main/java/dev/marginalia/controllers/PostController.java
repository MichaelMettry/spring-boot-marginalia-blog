package dev.marginalia.controllers;

import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.Viewer;
import dev.marginalia.dto.CreatePostRequest;
import dev.marginalia.dto.PageResponse;
import dev.marginalia.dto.PostDto;
import dev.marginalia.dto.PostEventDto;
import dev.marginalia.dto.PostSummaryDto;
import dev.marginalia.dto.TransitionRequest;
import dev.marginalia.dto.UpdatePostRequest;
import dev.marginalia.security.AppUserDetails;
import dev.marginalia.services.PostService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/posts")
public class PostController {

    private final PostService postService;

    public PostController(PostService postService) {
        this.postService = postService;
    }

    /** Public listing of published posts. */
    @GetMapping
    public PageResponse<PostSummaryDto> list(
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) UUID tagId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String sort) {
        return postService.listPublished(categoryId, tagId, page, size, sort);
    }

    /** The signed-in user's own posts in any state, optionally filtered by {@code status}. */
    @GetMapping("/mine")
    public PageResponse<PostSummaryDto> mine(
            @AuthenticationPrincipal AppUserDetails principal,
            @RequestParam(required = false) List<PostStatus> status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return postService.listMine(viewer(principal), status, page, size);
    }

    @GetMapping("/review-queue")
    @PreAuthorize("hasAnyRole('EDITOR', 'ADMIN')")
    public PageResponse<PostSummaryDto> reviewQueue(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return postService.reviewQueue(page, size);
    }

    @GetMapping("/{id}")
    public PostDto get(@AuthenticationPrincipal AppUserDetails principal, @PathVariable UUID id) {
        return postService.get(viewer(principal), id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostDto create(@AuthenticationPrincipal AppUserDetails principal,
                          @Valid @RequestBody CreatePostRequest request) {
        return postService.create(viewer(principal), request);
    }

    @PutMapping("/{id}")
    public PostDto update(@AuthenticationPrincipal AppUserDetails principal, @PathVariable UUID id,
                          @Valid @RequestBody UpdatePostRequest request) {
        return postService.update(viewer(principal), id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal AppUserDetails principal, @PathVariable UUID id) {
        postService.delete(viewer(principal), id);
    }

    /** Moves a post through the editorial workflow: submit, approve, request changes, archive, and so on. */
    @PostMapping("/{id}/transitions")
    public PostDto transition(@AuthenticationPrincipal AppUserDetails principal, @PathVariable UUID id,
                              @Valid @RequestBody TransitionRequest request) {
        return postService.transition(viewer(principal), id, request);
    }

    /** Review history of a post; visible to its author and the editorial team only. */
    @GetMapping("/{id}/events")
    public List<PostEventDto> events(@AuthenticationPrincipal AppUserDetails principal, @PathVariable UUID id) {
        return postService.events(viewer(principal), id);
    }

    private static Viewer viewer(AppUserDetails principal) {
        return AppUserDetails.viewerOf(principal);
    }
}
