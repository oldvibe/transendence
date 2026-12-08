package ma.wcupatlas.modules.auth;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.auth.entity.TermsAcceptance;
import ma.wcupatlas.modules.auth.repository.TermsAcceptanceRepository;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.assertj.core.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Import(PostgresProperties.class)
class AuthFlowIntegrationTest {

    @Autowired
    private WebApplicationContext webApplicationContext;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TermsAcceptanceRepository termsAcceptanceRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
            .apply(SecurityMockMvcConfigurers.springSecurity())
            .build();
        // Test schemas use Hibernate create-drop with Flyway disabled, so seed
        // the canonical production role explicitly for this registration flow.
        roleRepository.findByName("USER").orElseGet(() -> roleRepository.saveAndFlush(new Role("USER")));
    }

    @Test
    void registerLoginRefreshAndMeFlowWorks() throws Exception {
        String email = "alice-" + java.util.UUID.randomUUID() + "@example.com";
        Map<String, Object> register = Map.of(
            "email", email,
            "password", "StrongPass123!",
            "displayName", "Alice",
            "termsAccepted", true,
            "role", "ADMIN"
        );

        MvcResult registerResult = mockMvc.perform(post("/api/v1/auth/register")
                .header("X-Forwarded-For", "203.0.113.7, 10.0.0.1")
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.email").value(email))
            .andExpect(jsonPath("$.displayName").value("Alice"))
            .andReturn();

        UUID userId = UUID.fromString(objectMapper.readTree(registerResult.getResponse().getContentAsString())
            .get("id").asText());
        assertThat(userRepository.findById(userId).orElseThrow().getRoles())
            .extracting(Role::getName)
            .containsExactly("USER");
        List<TermsAcceptance> acceptances = termsAcceptanceRepository.findAllByUser_Id(userId);
        assertThat(acceptances).hasSize(1);
        assertThat(acceptances.get(0).getTermsVersion()).isEqualTo("v1.0");
        assertThat(acceptances.get(0).getAcceptedAt()).isNotNull();
        assertThat(acceptances.get(0).getIpAddress()).isEqualTo("203.0.113.7");

        Map<String, String> login = Map.of(
            "email", email,
            "password", "StrongPass123!"
        );

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(login)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").exists())
            .andExpect(jsonPath("$.refreshToken").exists())
            .andExpect(jsonPath("$.expiresIn").exists())
            .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString());
        String accessToken = loginJson.get("accessToken").asText();
        String refreshToken = loginJson.get("refreshToken").asText();

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").exists())
            .andExpect(jsonPath("$.refreshToken").exists())
            .andReturn();

        String rotatedRefreshToken = objectMapper.readTree(refreshResult.getResponse().getContentAsString())
            .get("refreshToken")
            .asText();
        assertThat(rotatedRefreshToken).isNotEqualTo(refreshToken);

        mockMvc.perform(get("/api/v1/users/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(email));

        mockMvc.perform(patch("/api/v1/users/me")
                .header("Authorization", "Bearer " + accessToken)
                .contentType(APPLICATION_JSON)
                .content("{\"displayName\":\"Alice Updated\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.displayName").value("Alice Updated"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + refreshToken + "\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("TOKEN_EXPIRED"));

        mockMvc.perform(post("/api/v1/auth/logout")
                .contentType(APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + rotatedRefreshToken + "\"}"))
            .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(APPLICATION_JSON)
                .content("{\"refreshToken\":\"" + rotatedRefreshToken + "\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("TOKEN_EXPIRED"));

        mockMvc.perform(get("/api/v1/users/me")
                .header("Accept-Language", "fr"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"))
            .andExpect(jsonPath("$.message").value("Veuillez vous connecter pour continuer."));

        mockMvc.perform(get("/api/v1/users/me")
                .header("Authorization", "Bearer invalid-token"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void securityErrorsAreLocalizedFromAcceptLanguage() throws Exception {
        mockMvc.perform(get("/api/v1/users/me")
                .header("Accept-Language", "fr"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Veuillez vous connecter pour continuer."));

        mockMvc.perform(get("/api/v1/users/me")
                .header("Accept-Language", "ar")
                .header("Authorization", "Bearer invalid"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_TOKEN"))
            .andExpect(jsonPath("$.message").value("انتهت جلستك. يرجى تسجيل الدخول مرة أخرى."));
    }

    @Test
    void twoFactorManagementRequiresAuthenticationButVerificationIsPublic() throws Exception {
        mockMvc.perform(post("/api/v1/auth/2fa/setup"))
            .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/2fa/verify")
                .contentType(APPLICATION_JSON)
                .content("{\"twoFactorToken\":\"invalid-token\",\"code\":\"123456\"}"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("TOKEN_EXPIRED"));
    }

    @Test
    void deletingCurrentUserRemovesAccountAndInvalidatesAccessToken() throws Exception {
        String email = "delete-" + java.util.UUID.randomUUID() + "@example.com";
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", "StrongPass123!",
                    "displayName", "Delete Test",
                    "termsAccepted", true))))
            .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", "StrongPass123!"))))
            .andExpect(status().isOk())
            .andReturn();
        String accessToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
            .get("accessToken")
            .asText();

        mockMvc.perform(delete("/api/v1/users/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/users/me")
                .header("Authorization", "Bearer " + accessToken))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_TOKEN"));
    }

    @Test
    void concurrentRefreshRequestsConsumeTokenOnlyOnce() throws Exception {
        String email = "race-" + java.util.UUID.randomUUID() + "@example.com";
        Map<String, Object> register = Map.of(
            "email", email,
            "password", "StrongPass123!",
            "displayName", "Race Test",
            "termsAccepted", true
        );
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(register)))
            .andExpect(status().isCreated());

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of(
                    "email", email,
                    "password", "StrongPass123!"))))
            .andExpect(status().isOk())
            .andReturn();
        String refreshToken = objectMapper.readTree(loginResult.getResponse().getContentAsString())
            .get("refreshToken")
            .asText();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Integer> first = executor.submit(() -> refreshAtSameTime(refreshToken, ready, start));
            Future<Integer> second = executor.submit(() -> refreshAtSameTime(refreshToken, ready, start));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            assertThat(first.get(10, TimeUnit.SECONDS)).isIn(200, 401);
            assertThat(second.get(10, TimeUnit.SECONDS)).isIn(200, 401);
            assertThat(java.util.List.of(first.get(), second.get())).containsExactlyInAnyOrder(200, 401);
        } finally {
            executor.shutdownNow();
        }
    }

    private int refreshAtSameTime(String refreshToken, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        if (!start.await(5, TimeUnit.SECONDS)) {
            throw new IllegalStateException("Timed out waiting to start refresh request");
        }
        return mockMvc.perform(post("/api/v1/auth/refresh")
                .contentType(APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("refreshToken", refreshToken))))
            .andReturn()
            .getResponse()
            .getStatus();
    }
}
