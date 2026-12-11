package dev.marginalia.controllers;

import dev.marginalia.config.SecurityConfig;
import dev.marginalia.domain.PostStatus;
import dev.marginalia.domain.Role;
import dev.marginalia.domain.WorkflowAction;
import dev.marginalia.dto.AuthorDto;
import dev.marginalia.dto.PageResponse;
import dev.marginalia.dto.PermissionsDto;
import dev.marginalia.dto.PostDto;
import dev.marginalia.dto.RefDto;
import dev.marginalia.exception.ResourceNotFoundException;
import dev.marginalia.repositories.UserRepository;
import dev.marginalia.security.AppUserDetails;
import dev.marginalia.security.JwtService;
import dev.marginalia.services.PostService;
import dev.marginalia.support.TestUsers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Checks the URL and method-level security rules and the error format, with the service layer mocked. */
@WebMvcTest(controllers = PostController.class)
@Import(SecurityConfig.class)
class PostControllerSecurityTest {

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    PostService postService;

    // Needed by SecurityConfig to build the JWT filter; not exercised here.
    @MockitoBean
    JwtService jwtService;

    @MockitoBean
    UserRepository userRepository;

    private static PostDto aPost(UUID id) {
        return new PostDto(id, "A title", "<p>Body</p>", PostStatus.IN_REVIEW, 1,
                new AuthorDto(UUID.randomUUID(), "Ada"), new RefDto(UUID.randomUUID(), "Engineering"), List.of(),
                Instant.parse("2026-12-10T10:00:00Z"), Instant.parse("2026-12-10T10:00:00Z"), null, null, 4L,
                new PermissionsDto(false, false, true, List.of(WorkflowAction.WITHDRAW)));
    }

    @Test
    void anyoneCanReadThePublicListing() throws Exception {
        when(postService.listPublished(any(), any(), anyInt(), anyInt(), any()))
                .thenReturn(new PageResponse<>(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/v1/posts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void anonymousVisitorsCannotCreatePosts() throws Exception {
        mockMvc.perform(post("/api/v1/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hello there\",\"content\":\"<p>some body text</p>\",\"categoryId\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.message").value("Authentication required"));
    }

    @Test
    void anonymousVisitorsCannotListTheirPosts() throws Exception {
        mockMvc.perform(get("/api/v1/posts/mine")).andExpect(status().isUnauthorized());
    }

    @Test
    void anonymousVisitorsCannotOpenTheReviewQueue() throws Exception {
        mockMvc.perform(get("/api/v1/posts/review-queue")).andExpect(status().isUnauthorized());
    }

    @Test
    void authorsCannotOpenTheReviewQueue() throws Exception {
        AppUserDetails author = TestUsers.principal(Role.AUTHOR);

        mockMvc.perform(get("/api/v1/posts/review-queue").with(user(author)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403));
    }

    @Test
    void editorsCanOpenTheReviewQueue() throws Exception {
        AppUserDetails editor = TestUsers.principal(Role.EDITOR);
        when(postService.reviewQueue(anyInt(), anyInt())).thenReturn(new PageResponse<>(List.of(), 0, 10, 0, 0));

        mockMvc.perform(get("/api/v1/posts/review-queue").with(user(editor)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray());
    }

    @Test
    void validationFailuresListEveryBadField() throws Exception {
        AppUserDetails author = TestUsers.principal(Role.AUTHOR);

        mockMvc.perform(post("/api/v1/posts")
                        .with(user(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"content\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.errors[?(@.field=='title')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field=='content')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field=='categoryId')]").exists());
    }

    @Test
    void malformedJsonIsABadRequestNotAServerError() throws Exception {
        AppUserDetails author = TestUsers.principal(Role.AUTHOR);

        mockMvc.perform(post("/api/v1/posts")
                        .with(user(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void anIdThatIsNotAUuidIsABadRequest() throws Exception {
        mockMvc.perform(get("/api/v1/posts/not-a-uuid"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingPostsAreReportedAsNotFound() throws Exception {
        UUID id = UUID.randomUUID();
        when(postService.get(any(), eq(id))).thenThrow(new ResourceNotFoundException("Post not found"));

        mockMvc.perform(get("/api/v1/posts/{id}", id))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Post not found"));
    }

    @Test
    void signedInUsersCanRequestATransition() throws Exception {
        AppUserDetails author = TestUsers.principal(Role.AUTHOR);
        UUID id = UUID.randomUUID();
        when(postService.transition(any(), eq(id), any())).thenReturn(aPost(id));

        mockMvc.perform(post("/api/v1/posts/{id}/transitions", id)
                        .with(user(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"SUBMIT\",\"comment\":\"Ready\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions.actions[0]").value("WITHDRAW"));
    }

    @Test
    void anUnknownWorkflowActionIsABadRequest() throws Exception {
        AppUserDetails author = TestUsers.principal(Role.AUTHOR);

        mockMvc.perform(post("/api/v1/posts/{id}/transitions", UUID.randomUUID())
                        .with(user(author))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"EXPLODE\"}"))
                .andExpect(status().isBadRequest());
    }
}
