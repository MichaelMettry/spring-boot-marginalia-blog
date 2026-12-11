package dev.marginalia.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end check of the whole stack against a real PostgreSQL: Flyway migrations, Hibernate schema validation,
 * security, the editorial workflow and the public listing. Skipped automatically when Docker is not available.
 */
@SpringBootTest(properties = {
        "app.security.jwt-secret=integration-test-secret-integration-test-secret",
        "app.bootstrap.admin-email=admin@it.test",
        "app.bootstrap.admin-password=Admin-Password-1"
})
@AutoConfigureMockMvc
@Testcontainers(disabledWithoutDocker = true)
class EditorialWorkflowIT {

    private static final String AUTH = "Authorization";

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    MockMvc mockMvc;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void aPostTravelsFromDraftToPublishedThroughReview() throws Exception {
        String adminToken = login("admin@it.test", "Admin-Password-1");
        String authorToken = register("Ada Author", "ada@it.test");
        String otherToken = register("Bob Other", "bob@it.test");

        // Only the editorial team manages categories.
        mockMvc.perform(authed(post("/api/v1/categories"), authorToken).content(json(Map.of("name", "Engineering"))))
                .andExpect(status().isForbidden());
        String categoryId = id(mockMvc.perform(authed(post("/api/v1/categories"), adminToken)
                        .content(json(Map.of("name", "Engineering"))))
                .andExpect(status().isCreated()).andReturn());

        // An author writes a draft; unsafe HTML is removed on the way in.
        MvcResult created = mockMvc.perform(authed(post("/api/v1/posts"), authorToken).content(json(Map.of(
                        "title", "Hello Marginalia",
                        "content", "<p>This body is long enough to be accepted.</p><script>alert(1)</script>",
                        "categoryId", categoryId,
                        "tagIds", List.of()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andExpect(jsonPath("$.content").value("<p>This body is long enough to be accepted.</p>"))
                .andExpect(jsonPath("$.permissions.actions[0]").value("SUBMIT"))
                .andReturn();
        String postId = id(created);

        // Drafts are invisible to the public and to other authors.
        mockMvc.perform(get("/api/v1/posts/{id}", postId)).andExpect(status().isNotFound());
        mockMvc.perform(authed(get("/api/v1/posts/{id}", postId), otherToken)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/posts")).andExpect(jsonPath("$.totalElements").value(0));

        // An edit based on an out-of-date version is rejected.
        long version = version(created);
        mockMvc.perform(authed(put("/api/v1/posts/{id}", postId), authorToken)
                        .content(json(update("Hello Marginalia", categoryId, version + 5))))
                .andExpect(status().isConflict());

        // The author submits; authors cannot approve, editors see it in the queue.
        transition(authorToken, postId, "SUBMIT", "Ready for review").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"));
        transition(authorToken, postId, "APPROVE", null).andExpect(status().isForbidden());
        mockMvc.perform(authed(get("/api/v1/posts/review-queue"), authorToken)).andExpect(status().isForbidden());
        mockMvc.perform(authed(get("/api/v1/posts/review-queue"), adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(postId));

        // Requesting changes needs an explanation.
        transition(adminToken, postId, "REQUEST_CHANGES", null).andExpect(status().isBadRequest());
        transition(adminToken, postId, "REQUEST_CHANGES", "Please add an introduction").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHANGES_REQUESTED"));

        // The author revises (with the current version) and resubmits.
        long current = version(mockMvc.perform(authed(get("/api/v1/posts/{id}", postId), authorToken))
                .andExpect(status().isOk()).andReturn());
        mockMvc.perform(authed(put("/api/v1/posts/{id}", postId), authorToken)
                        .content(json(update("Hello Marginalia, revised", categoryId, current))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Hello Marginalia, revised"));
        transition(authorToken, postId, "SUBMIT", null).andExpect(status().isOk());

        // An editor approves; the post is now public.
        transition(adminToken, postId, "APPROVE", "Looks good").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PUBLISHED"));
        mockMvc.perform(get("/api/v1/posts/{id}", postId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Hello Marginalia, revised"));
        mockMvc.perform(get("/api/v1/posts"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].excerpt").value("An updated body that is certainly long enough."));
        mockMvc.perform(get("/api/v1/categories")).andExpect(jsonPath("$[0].postCount").value(1));

        // The review history is private to the author and the editorial team, and complete.
        mockMvc.perform(get("/api/v1/posts/{id}/events", postId)).andExpect(status().isUnauthorized());
        mockMvc.perform(authed(get("/api/v1/posts/{id}/events", postId), otherToken)).andExpect(status().isForbidden());
        mockMvc.perform(authed(get("/api/v1/posts/{id}/events", postId), authorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[1].action").value("REQUEST_CHANGES"))
                .andExpect(jsonPath("$[1].comment").value("Please add an introduction"))
                .andExpect(jsonPath("$[3].action").value("APPROVE"));

        // Authors cannot delete or edit published work.
        mockMvc.perform(authed(delete("/api/v1/posts/{id}", postId), authorToken)).andExpect(status().isForbidden());
        mockMvc.perform(authed(put("/api/v1/posts/{id}", postId), authorToken)
                        .content(json(update("Sneaky edit", categoryId, version(mockMvc.perform(
                                authed(get("/api/v1/posts/{id}", postId), authorToken)).andReturn())))))
                .andExpect(status().isForbidden());
    }

    @Test
    void validationErrorsAreReportedFieldByField() throws Exception {
        String token = register("Val Idator", "val@it.test");

        mockMvc.perform(authed(post("/api/v1/posts"), token).content("{\"title\":\"x\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[?(@.field=='title')]").exists())
                .andExpect(jsonPath("$.errors[?(@.field=='categoryId')]").exists());
    }

    @Test
    void repeatedWrongPasswordsLockTheAccountOutTemporarily() throws Exception {
        register("Lock Out", "lockout@it.test");
        String wrong = json(Map.of("email", "lockout@it.test", "password", "wrong-password"));

        for (int attempt = 0; attempt < 5; attempt++) {
            mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content(wrong))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void thePublicHealthEndpointIsReachableWithoutAToken() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    // ------------------------------------------------------------------ helpers

    private String register(String name, String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("name", name, "email", email, "password", "Password-123"))))
                .andExpect(status().isCreated())
                .andReturn();
        return tree(result).get("token").asText();
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return tree(result).get("token").asText();
    }

    private org.springframework.test.web.servlet.ResultActions transition(String token, String postId, String action,
                                                                           String comment) throws Exception {
        Map<String, Object> body = comment == null
                ? Map.of("action", action)
                : Map.of("action", action, "comment", comment);
        return mockMvc.perform(authed(post("/api/v1/posts/{id}/transitions", postId), token).content(json(body)));
    }

    private static MockHttpServletRequestBuilder authed(MockHttpServletRequestBuilder request, String token) {
        return request.header(AUTH, "Bearer " + token).contentType(MediaType.APPLICATION_JSON);
    }

    private static Map<String, Object> update(String title, String categoryId, long version) {
        return Map.of(
                "title", title,
                "content", "<p>An updated body that is certainly long enough.</p>",
                "categoryId", categoryId,
                "tagIds", List.of(),
                "version", version);
    }

    private String json(Object value) throws Exception {
        return objectMapper.writeValueAsString(value);
    }

    private JsonNode tree(MvcResult result) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private String id(MvcResult result) throws Exception {
        return tree(result).get("id").asText();
    }

    private long version(MvcResult result) throws Exception {
        return tree(result).get("version").asLong();
    }
}
