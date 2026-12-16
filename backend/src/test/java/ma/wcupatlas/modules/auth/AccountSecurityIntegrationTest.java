package ma.wcupatlas.modules.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.samstevens.totp.code.DefaultCodeGenerator;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.SessionTestSupport;
import ma.wcupatlas.modules.auth.service.GoogleIdentityService;
import ma.wcupatlas.modules.auth.service.LoginAttemptLimiter;
import ma.wcupatlas.modules.auth.service.TwoFactorService;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

/** Account rules that only show up over real HTTP sessions, parallel requests and PostgreSQL. */
@SpringBootTest(
    webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
    // 32 zero bytes: a throwaway key for encrypting test secrets.
    properties = "app.2fa.encryption-key=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=")
@Import(PostgresProperties.class)
class AccountSecurityIntegrationTest {

    private static final String PASSWORD = "StrongPass123!";
    private static final int MAX_TWO_FACTOR_ATTEMPTS = 5;
    private static final ObjectMapper JSON = new ObjectMapper();

    @LocalServerPort private int port;
    @Autowired private UserRepository users;
    @Autowired private RoleRepository roles;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private TwoFactorService twoFactorService;
    @MockitoBean private GoogleIdentityService googleIdentityService;

    private final HttpClient client = HttpClient.newHttpClient();

    @BeforeEach
    void setUp() {
        roles.findByName("USER").orElseGet(() -> roles.saveAndFlush(new Role("USER")));
    }

    @Test
    void parallelWrongTwoFactorCodesCannotExceedTheAttemptLimit() throws Exception {
        User user = createUser();
        twoFactorService.setup(user.getId());
        User enrolled = users.findById(user.getId()).orElseThrow();
        enrolled.setTwoFactorEnabled(true);
        users.saveAndFlush(enrolled);
        String pendingSession = SessionTestSupport.loginCookie(port, user.getEmail(), PASSWORD);

        List<HttpResponse<String>> responses = inParallel(30, () ->
            send("POST", "/api/v1/auth/2fa/verify", pendingSession, Map.of("code", "not-a-code")));

        assertThat(responses).filteredOn(response -> "INVALID_TWO_FACTOR_CODE".equals(code(response)))
            .as("codes evaluated before the account locks")
            .hasSize(MAX_TWO_FACTOR_ATTEMPTS);
        assertThat(responses).filteredOn(response -> "TWO_FACTOR_LOCKED".equals(code(response)))
            .hasSize(30 - MAX_TWO_FACTOR_ATTEMPTS);
    }

    @Test
    void changingThePasswordSignsOutOtherSessionsButKeepsTheCurrentOne() throws Exception {
        User user = createUser();
        String current = SessionTestSupport.loginCookie(port, user.getEmail(), PASSWORD);
        String other = SessionTestSupport.loginCookie(port, user.getEmail(), PASSWORD);

        HttpResponse<String> change = send("PATCH", "/api/v1/users/me/password", current,
            Map.of("currentPassword", PASSWORD, "newPassword", "AnotherPass123!"));

        assertThat(change.statusCode()).isEqualTo(204);
        String renewed = "JSESSIONID=" + SessionTestSupport.cookieValue(change, "JSESSIONID");
        assertThat(send("GET", "/api/v1/users/me", renewed, null).statusCode()).isEqualTo(200);
        assertThat(send("GET", "/api/v1/users/me", current, null).statusCode())
            .as("a copy of the old session cookie stops working").isEqualTo(401);
        assertThat(send("GET", "/api/v1/users/me", other, null).statusCode()).isEqualTo(401);
    }

    @Test
    void twoFactorChallengeStartedWithTheOldPasswordCannotBeCompleted() throws Exception {
        User user = createUser();
        String setupSession = SessionTestSupport.loginCookie(port, user.getEmail(), PASSWORD);
        String secret = twoFactorService.setup(user.getId()).secret();
        String recoveryCode = JSON.readTree(send("POST", "/api/v1/auth/2fa/enable", setupSession,
            Map.of("code", totp(secret))).body()).path("recoveryCodes").path(0).asText();
        assertThat(recoveryCode).isNotBlank();
        String pendingSession = SessionTestSupport.loginCookie(port, user.getEmail(), PASSWORD);

        assertThat(send("PATCH", "/api/v1/users/me/password", setupSession,
            Map.of("currentPassword", PASSWORD, "newPassword", "AnotherPass123!")).statusCode()).isEqualTo(204);

        HttpResponse<String> verify = send("POST", "/api/v1/auth/2fa/verify", pendingSession,
            Map.of("code", recoveryCode));
        assertThat(verify.statusCode()).isEqualTo(401);
        assertThat(code(verify)).isEqualTo("AUTH_REQUIRED");
    }

    @Test
    void passwordsOverTheBcryptLimitAreRejectedInsteadOfFailing() throws Exception {
        // 40 Arabic letters are 80 bytes in UTF-8, above the 72 bytes BCrypt accepts.
        String tooManyBytes = "ب".repeat(40);
        HttpResponse<String> register = send("POST", "/api/v1/auth/register", null, Map.of(
            "email", UUID.randomUUID() + "@example.com", "password", tooManyBytes,
            "displayName", "Long password", "termsAccepted", true));
        assertThat(register.statusCode()).isEqualTo(400);
        assertThat(code(register)).isEqualTo("PASSWORD_TOO_LONG");

        User user = createUser();
        HttpResponse<String> change = send("PATCH", "/api/v1/users/me/password",
            SessionTestSupport.loginCookie(port, user.getEmail(), PASSWORD),
            Map.of("currentPassword", PASSWORD, "newPassword", "a".repeat(73)));
        assertThat(change.statusCode()).isEqualTo(400);
        assertThat(code(change)).isEqualTo("PASSWORD_TOO_LONG");
    }

    /** 7 MB is above the limit of the server itself, so the upload never reaches the image checks. */
    @Test
    void uploadsOverTheServerLimitUseTheStandardErrorShape() throws Exception {
        String session = SessionTestSupport.loginCookie(port, createUser().getEmail(), PASSWORD);
        String csrf = UUID.randomUUID().toString();
        String body = "--limit\r\nContent-Disposition: form-data; name=\"file\"; filename=\"big.png\"\r\n"
            + "Content-Type: image/png\r\n\r\n" + "0".repeat(7 * 1024 * 1024) + "\r\n--limit--\r\n";

        HttpResponse<String> response = client.send(HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/api/v1/users/me/avatar"))
            .header(HttpHeaders.CONTENT_TYPE, "multipart/form-data; boundary=limit")
            .header(HttpHeaders.COOKIE, "XSRF-TOKEN=" + csrf + "; " + session)
            .header("X-XSRF-TOKEN", csrf)
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build(), HttpResponse.BodyHandlers.ofString());

        assertThat(response.statusCode()).isEqualTo(413);
        assertThat(code(response)).as(response.body()).isEqualTo("PAYLOAD_TOO_LARGE");
        assertThat(JSON.readTree(response.body()).path("success").isBoolean()).isTrue();
    }

    @Test
    void passwordsAtTheBcryptLimitStillWork() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String longest = "a".repeat(72);
        assertThat(send("POST", "/api/v1/auth/register", null, Map.of(
            "email", email, "password", longest,
            "displayName", "Long password", "termsAccepted", true)).statusCode()).isEqualTo(201);
        assertThat(SessionTestSupport.loginCookie(port, email, longest)).startsWith("JSESSIONID=");
    }

    @Test
    void emailsLongerThanTheColumnAreRejectedInsteadOfFailing() throws Exception {
        String label = "b".repeat(60);
        String email = "a".repeat(60) + "@" + String.join(".", label, label, label, label) + ".com";
        HttpResponse<String> register = send("POST", "/api/v1/auth/register", null, Map.of(
            "email", email, "password", PASSWORD, "displayName", "Long email", "termsAccepted", true));
        assertThat(register.statusCode()).isEqualTo(400);
        assertThat(code(register)).isEqualTo("INVALID_EMAIL");
    }

    /** Registration does not prove who owns an email; a Google sign-in does. */
    @Test
    void googleSignInTakesTheAccountBackFromWhoeverRegisteredTheEmailFirst() throws Exception {
        User user = createUser();
        String squatter = SessionTestSupport.loginCookie(port, user.getEmail(), PASSWORD);

        HttpResponse<String> google = googleLogin(user.getEmail(), "google-" + user.getId());

        assertThat(google.statusCode()).isEqualTo(200);
        String owner = "JSESSIONID=" + SessionTestSupport.cookieValue(google, "JSESSIONID");
        HttpResponse<String> me = send("GET", "/api/v1/users/me", owner, null);
        assertThat(me.statusCode()).isEqualTo(200);
        assertThat(JSON.readTree(me.body()).path("hasPassword").asBoolean()).isFalse();
        assertThat(send("GET", "/api/v1/users/me", squatter, null).statusCode())
            .as("sessions opened with the old password end").isEqualTo(401);
        assertThat(code(login(user.getEmail(), PASSWORD))).isEqualTo("INVALID_CREDENTIALS");
    }

    /** Google allows longer names than our column, and the owner cannot shorten it before signing in. */
    @Test
    void googleSignInWorksWithANameLongerThanTheColumn() throws Exception {
        String email = UUID.randomUUID() + "@example.com";

        HttpResponse<String> google = googleLogin(email, "google-" + email, "é".repeat(121));

        assertThat(google.statusCode()).isEqualTo(200);
        assertThat(users.findByEmailIgnoreCase(email).orElseThrow().getDisplayName()).isEqualTo("é".repeat(120));
    }

    @Test
    void googleAccountCanTurnTwoFactorOnAndOff() throws Exception {
        String email = UUID.randomUUID() + "@example.com";
        String session = "JSESSIONID="
            + SessionTestSupport.cookieValue(googleLogin(email, "google-" + email), "JSESSIONID");
        UUID userId = users.findByEmailIgnoreCase(email).orElseThrow().getId();
        String secret = twoFactorService.setup(userId).secret();
        assertThat(send("POST", "/api/v1/auth/2fa/enable", session, Map.of("code", totp(secret))).statusCode())
            .isEqualTo(200);
        assertThat(googleLogin(email, "google-" + email).body()).contains("twoFactorRequired");

        assertThat(send("POST", "/api/v1/auth/2fa/disable", session, Map.of("code", totp(secret))).statusCode())
            .isEqualTo(204);
        assertThat(users.findById(userId).orElseThrow().isTwoFactorEnabled()).isFalse();
    }

    @Test
    void turningTwoFactorOffStillNeedsThePasswordWhenThereIsOne() throws Exception {
        User user = createUser();
        String session = SessionTestSupport.loginCookie(port, user.getEmail(), PASSWORD);
        String secret = twoFactorService.setup(user.getId()).secret();
        send("POST", "/api/v1/auth/2fa/enable", session, Map.of("code", totp(secret)));

        assertThat(send("POST", "/api/v1/auth/2fa/disable", session, Map.of("code", totp(secret))).statusCode())
            .isEqualTo(400);
        assertThat(users.findById(user.getId()).orElseThrow().isTwoFactorEnabled()).isTrue();
    }

    @Test
    void parallelWrongPasswordsCannotExceedTheAttemptLimit() throws Exception {
        User user = createUser();

        List<HttpResponse<String>> responses = inParallel(30, () -> login(user.getEmail(), "wrong"));

        assertThat(responses).filteredOn(response -> response.statusCode() == 401)
            .hasSize(LoginAttemptLimiter.MAX_ATTEMPTS);
        assertThat(responses).filteredOn(response -> "TOO_MANY_LOGIN_ATTEMPTS".equals(code(response)))
            .hasSize(30 - LoginAttemptLimiter.MAX_ATTEMPTS)
            .allMatch(response -> response.statusCode() == 429);
        assertThat(login(user.getEmail(), PASSWORD).statusCode()).as("blocked for now").isEqualTo(429);
        assertThat(login(createUser().getEmail(), PASSWORD).statusCode()).as("others can sign in").isEqualTo(200);
    }

    @Test
    void loginAnswersTheSameForEveryAccountItRefuses() throws Exception {
        User known = createUser();
        User disabled = createUser();
        disabled.setEnabled(false);
        users.saveAndFlush(disabled);
        User google = createUser();
        google.setPasswordHash(null);
        users.saveAndFlush(google);

        for (String email : List.of(
                known.getEmail(), disabled.getEmail(), google.getEmail(), UUID.randomUUID() + "@example.com")) {
            HttpResponse<String> response = login(email, "wrong");
            assertThat(response.statusCode()).isEqualTo(401);
            assertThat(code(response)).isEqualTo("INVALID_CREDENTIALS");
        }
        assertThat(code(login(disabled.getEmail(), PASSWORD)))
            .as("only the owner learns that the account is disabled").isEqualTo("ACCOUNT_DISABLED");
    }

    private HttpResponse<String> login(String email, String password) throws Exception {
        return send("POST", "/api/v1/auth/login", null, Map.of("email", email, "password", password));
    }

    /** Google itself is replaced: only the checks done after its token is verified run here. */
    private HttpResponse<String> googleLogin(String email, String subject) throws Exception {
        return googleLogin(email, subject, "Google user");
    }

    private HttpResponse<String> googleLogin(String email, String subject, String name) throws Exception {
        when(googleIdentityService.verify(subject)).thenReturn(Jwt.withTokenValue(subject)
            .header("alg", "RS256")
            .subject(subject)
            .claim("email", email)
            .claim("name", name)
            .build());
        return send("POST", "/api/v1/auth/google", null, Map.of("idToken", subject));
    }

    private static String totp(String secret) throws Exception {
        return new DefaultCodeGenerator().generate(secret, System.currentTimeMillis() / 1000 / 30);
    }

    private User createUser() {
        User user = new User();
        user.setEmail(UUID.randomUUID() + "@example.com");
        user.setDisplayName("Account test");
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.getRoles().add(roles.findByName("USER").orElseThrow());
        return users.saveAndFlush(user);
    }

    private static String code(HttpResponse<String> response) {
        try {
            JsonNode body = JSON.readTree(response.body());
            return body.path("code").asText();
        } catch (java.io.IOException exception) {
            throw new java.io.UncheckedIOException(exception);
        }
    }

    /** Sends one request with a valid CSRF token, as the frontend does. */
    private HttpResponse<String> send(String method, String path, String sessionCookie, Map<String, ?> body)
            throws Exception {
        String csrf = UUID.randomUUID().toString();
        HttpRequest.BodyPublisher publisher = body == null
            ? HttpRequest.BodyPublishers.noBody()
            : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body));
        return client.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header(HttpHeaders.CONTENT_TYPE, "application/json")
            .header(HttpHeaders.COOKIE,
                "XSRF-TOKEN=" + csrf + (sessionCookie == null ? "" : "; " + sessionCookie))
            .header("X-XSRF-TOKEN", csrf)
            .method(method, publisher)
            .build(), HttpResponse.BodyHandlers.ofString());
    }

    private static <T> List<T> inParallel(int count, Callable<T> task) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(count);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<T>> futures = new ArrayList<>();
            for (int i = 0; i < count; i++) {
                futures.add(pool.submit(() -> {
                    start.await();
                    return task.call();
                }));
            }
            start.countDown();
            List<T> results = new ArrayList<>();
            for (Future<T> future : futures) {
                results.add(future.get());
            }
            return results;
        } finally {
            pool.shutdownNow();
        }
    }
}
