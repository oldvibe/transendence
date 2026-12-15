package ma.wcupatlas.modules.friend.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

/**
 * End-to-end friend request workflow over HTTP with the real security filter
 * chain, authenticated test principals and PostgreSQL schema: request, inbox/outbox,
 * accept, reject, re-request after rejection, friendship removal and the
 * ownership rules around those operations.
 */
@SpringBootTest
@Import(PostgresProperties.class)
class FriendFlowIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private UserRepository users;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
            .apply(springSecurity())
            .build();
    }

    @Test
    void requestAcceptListAndRemoveFriendship() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        User carol = createUser("Carol");
        MvcResult created = mockMvc.perform(post("/api/v1/friends/requests/{userId}", bob.getId())
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.requester.id").value(alice.getId().toString()))
            .andExpect(jsonPath("$.addressee.id").value(bob.getId().toString()))
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andReturn();
        UUID requestId = UUID.fromString(objectMapper
            .readTree(created.getResponse().getContentAsString())
            .get("id").asText());

        mockMvc.perform(get("/api/v1/friends/requests/received")
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(requestId.toString()))
            .andExpect(jsonPath("$[0].requester.id").value(alice.getId().toString()));

        mockMvc.perform(get("/api/v1/friends/requests/sent")
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(requestId.toString()))
            .andExpect(jsonPath("$[0].addressee.id").value(bob.getId().toString()));

        mockMvc.perform(get("/api/v1/friends")
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(post("/api/v1/friends/requests/{requestId}/accept", requestId)
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(carol))).with(csrf()))
            .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/friends/requests/{requestId}/accept", requestId)
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(alice.getId().toString()))
            .andExpect(jsonPath("$.displayName").value("Alice"));

        mockMvc.perform(get("/api/v1/friends")
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(bob.getId().toString()));
        mockMvc.perform(get("/api/v1/friends")
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(alice.getId().toString()));

        mockMvc.perform(post("/api/v1/friends/requests/{userId}", bob.getId())
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf()))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("CONFLICT"));

        mockMvc.perform(delete("/api/v1/friends/{userId}", bob.getId())
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf()))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/friends")
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void rejectionIsRecordedAndThePairCanTryAgainInTheOtherDirection() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        UUID requestId = sendRequest(alice, bob.getId());

        mockMvc.perform(post("/api/v1/friends/requests/{requestId}/reject", requestId)
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("REJECTED"));

        mockMvc.perform(get("/api/v1/friends/requests/received")
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$").isEmpty());
        mockMvc.perform(get("/api/v1/friends/requests/received")
                .param("status", "REJECTED")
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].id").value(requestId.toString()));

        mockMvc.perform(post("/api/v1/friends/requests/{requestId}/accept", requestId)
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))).with(csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        MvcResult retried = mockMvc.perform(post("/api/v1/friends/requests/{userId}", alice.getId())
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(bob))).with(csrf()))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.status").value("PENDING"))
            .andExpect(jsonPath("$.requester.id").value(bob.getId().toString()))
            .andExpect(jsonPath("$.addressee.id").value(alice.getId().toString()))
            .andReturn();
        UUID retriedId = UUID.fromString(objectMapper
            .readTree(retried.getResponse().getContentAsString())
            .get("id").asText());
        assertThat(retriedId).isEqualTo(requestId);

        mockMvc.perform(post("/api/v1/friends/requests/{requestId}/accept", retriedId)
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(bob.getId().toString()));
    }

    @Test
    void requestsAreValidatedAndRequireAuthentication() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        mockMvc.perform(post("/api/v1/friends/requests/{userId}", bob.getId()).with(csrf()))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));

        mockMvc.perform(post("/api/v1/friends/requests/{userId}", alice.getId())
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf()))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        mockMvc.perform(post("/api/v1/friends/requests/{userId}", UUID.randomUUID())
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf()))
            .andExpect(status().isNotFound());

        UUID pending = sendRequest(alice, bob.getId());
        assertThat(pending).isNotNull();

        mockMvc.perform(delete("/api/v1/friends/{userId}", bob.getId())
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(alice))).with(csrf()))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private UUID sendRequest(User requester, UUID addresseeId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/friends/requests/{userId}", addresseeId)
                .with(SecurityMockMvcRequestPostProcessors.user(UserPrincipal.from(requester))).with(csrf()))
            .andExpect(status().isCreated())
            .andReturn();
        return UUID.fromString(objectMapper
            .readTree(result.getResponse().getContentAsString())
            .get("id").asText());
    }

    private User createUser(String displayName) {
        User user = new User();
        user.setEmail(displayName.toLowerCase() + "-" + UUID.randomUUID() + "@example.com");
        user.setDisplayName(displayName);
        user.setPasswordHash("unused");
        return users.saveAndFlush(user);
    }

}
