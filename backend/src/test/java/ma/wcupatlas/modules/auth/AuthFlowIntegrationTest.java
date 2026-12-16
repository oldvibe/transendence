package ma.wcupatlas.modules.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.UUID;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.mock.web.MockHttpSession;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(PostgresProperties.class)
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_CLASS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class AuthFlowIntegrationTest {

    private static final String PASSWORD = "StrongPass123!";
    private static final ObjectMapper JSON = new ObjectMapper();

    @LocalServerPort
    private int port;

    @Autowired private WebApplicationContext webApplicationContext;
    @Autowired private RoleRepository roleRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
            .apply(SecurityMockMvcConfigurers.springSecurity())
            .build();
        roleRepository.findByName("USER").orElseGet(() -> roleRepository.saveAndFlush(new Role("USER")));
    }

    /** A browser keeps its session cookie after the server restarts or the session times out. */
    @Test
    @Order(3)
    void expiredSessionCookieActsAsSignedOut() throws Exception {
        User user = createUser();
        RequestPostProcessor expired = request -> {
            request.setRequestedSessionId("expired-session");
            request.setRequestedSessionIdValid(false);
            return request;
        };

        mockMvc.perform(get("/api/v1/cities").with(expired)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/auth/csrf").with(expired)).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/users/me").with(expired))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));
        mockMvc.perform(post("/api/v1/auth/login").with(expired).with(csrf())
                .contentType(APPLICATION_JSON)
                .content(JSON.writeValueAsString(java.util.Map.of("email", user.getEmail(), "password", PASSWORD))))
            .andExpect(status().isOk());
    }

    @Test
    @Order(2)
    void loginCreatesSessionAndProtectedEndpointUsesItUntilLogout() throws Exception {
        User user = createUser();
        mockMvc.perform(get("/api/v1/users/me"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("AUTH_REQUIRED"));

        mockMvc.perform(post("/api/v1/auth/login").with(csrf())
                .contentType(APPLICATION_JSON)
                .content(JSON.writeValueAsString(java.util.Map.of("email", user.getEmail(), "password", "wrong"))))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

        MvcResult login = mockMvc.perform(post("/api/v1/auth/login").with(csrf())
                .contentType(APPLICATION_JSON)
                .content(JSON.writeValueAsString(java.util.Map.of("email", user.getEmail(), "password", PASSWORD))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").doesNotExist())
            .andExpect(jsonPath("$.refreshToken").doesNotExist())
            .andReturn();
        MockHttpSession session = (MockHttpSession) login.getRequest().getSession(false);
        assertThat(session).isNotNull();

        mockMvc.perform(get("/api/v1/users/me").session(session))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(user.getEmail()));

        mockMvc.perform(post("/api/v1/auth/logout").with(csrf()).session(session))
            .andExpect(status().isNoContent());
        assertThat(session.isInvalid()).isTrue();

        mockMvc.perform(get("/api/v1/users/me"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    @Order(1)
    void csrfBootstrapAndRealSessionCookieHaveExpectedAttributes() throws Exception {
        User user = createUser();
        HttpClient client = HttpClient.newHttpClient();
        HttpResponse<String> csrfResponse = client.send(HttpRequest.newBuilder(
                URI.create(baseUrl() + "/api/v1/auth/csrf"))
            .GET()
            .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(csrfResponse.statusCode()).isEqualTo(200);
        JsonNode csrfBody = JSON.readTree(csrfResponse.body());
        String csrfToken = csrfBody.get("token").asText();
        String csrfCookie = cookieValue(csrfResponse, "XSRF-TOKEN");
        assertThat(csrfCookie).isEqualTo(csrfToken);

        HttpResponse<String> loginResponse = client.send(HttpRequest.newBuilder(
                URI.create(baseUrl() + "/api/v1/auth/login"))
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .header(HttpHeaders.COOKIE, "XSRF-TOKEN=" + csrfCookie)
            .header("X-XSRF-TOKEN", csrfToken)
            .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(
                java.util.Map.of("email", user.getEmail(), "password", PASSWORD))))
            .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(loginResponse.statusCode()).as(loginResponse.body()).isEqualTo(200);
        assertThat(loginResponse.body()).doesNotContain("accessToken", "refreshToken");

        String sessionCookie = cookieValue(loginResponse, "JSESSIONID");
        String sessionSetCookie = setCookie(loginResponse, "JSESSIONID");
        assertThat(sessionSetCookie).contains("HttpOnly", "SameSite=Lax").doesNotContain("Secure");

        HttpResponse<String> currentUser = client.send(HttpRequest.newBuilder(
                URI.create(baseUrl() + "/api/v1/users/me"))
            .header(HttpHeaders.COOKIE, "JSESSIONID=" + sessionCookie)
            .GET()
            .build(), HttpResponse.BodyHandlers.ofString());
        assertThat(currentUser.statusCode()).isEqualTo(200);
    }

    private User createUser() {
        User user = new User();
        user.setEmail("session-" + UUID.randomUUID() + "@example.com");
        user.setDisplayName("Session User");
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.getRoles().add(roleRepository.findByName("USER").orElseThrow());
        return userRepository.saveAndFlush(user);
    }

    private String baseUrl() {
        return "http://localhost:" + port;
    }

    private static String setCookie(HttpResponse<?> response, String name) {
        return response.headers().allValues(HttpHeaders.SET_COOKIE).stream()
            .filter(value -> value.startsWith(name + "="))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Missing " + name + " cookie"));
    }

    private static String cookieValue(HttpResponse<?> response, String name) {
        return setCookie(response, name).split(";", 2)[0].substring(name.length() + 1);
    }
}
