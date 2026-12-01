package ma.wcupatlas.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", "test-signing-secret-with-at-least-256-bits");
        ReflectionTestUtils.setField(jwtService, "accessExpirationMs", 900_000L);
        ReflectionTestUtils.setField(jwtService, "refreshExpirationMs", 604_800_000L);
        ReflectionTestUtils.invokeMethod(jwtService, "init");
    }

    @Test
    void accessTokenHasExpectedSubjectTypeAndLifetime() {
        User user = userWithRoles(new Role("USER"));
        Instant beforeIssue = Instant.now();

        String token = jwtService.generateAccessToken(user);

        assertThat(jwtService.validateToken(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(user.getId());
        assertThat(jwtService.extractTokenType(token)).isEqualTo("ACCESS");
        assertThat(jwtService.extractTokenId(token)).isNotBlank();
        assertThat(Duration.between(beforeIssue, jwtService.extractExpiration(token)))
            .isBetween(Duration.ofMinutes(14), Duration.ofMinutes(16));
    }

    @Test
    void refreshTokenHasSevenDayLifetimeAndDeterministicAdminRoleClaim() {
        User user = userWithRoles(new Role("USER"), new Role("ADMIN"));
        Instant beforeIssue = Instant.now();

        String token = jwtService.generateRefreshToken(user);

        assertThat(jwtService.validateToken(token)).isTrue();
        assertThat(jwtService.extractTokenType(token)).isEqualTo("REFRESH");
        assertThat(jwtService.extractRole(token)).isEqualTo("ROLE_ADMIN");
        assertThat(Duration.between(beforeIssue, jwtService.extractExpiration(token)))
            .isBetween(Duration.ofDays(6).plusHours(23), Duration.ofDays(7).plusMinutes(1));
    }

    @Test
    void invalidTokenDoesNotValidate() {
        assertThat(jwtService.validateToken("not-a-jwt")).isFalse();
    }

    @Test
    void expiredAccessTokenDoesNotValidate() {
        ReflectionTestUtils.setField(jwtService, "accessExpirationMs", -1_000L);

        String token = jwtService.generateAccessToken(userWithRoles(new Role("USER")));

        assertThat(jwtService.validateToken(token)).isFalse();
    }

    @Test
    void rejectsSigningSecretShorterThan256Bits() {
        JwtService weakService = new JwtService();
        ReflectionTestUtils.setField(weakService, "secret", "short-secret");

        org.assertj.core.api.Assertions.assertThatThrownBy(weakService::init)
            .isInstanceOf(IllegalStateException.class)
            .hasMessage("app.jwt.secret must contain at least 32 UTF-8 bytes");
    }

    private User userWithRoles(Role... roles) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        user.setEmail("alice@example.com");
        user.setPasswordHash("hash");
        user.setDisplayName("Alice");
        user.getRoles().addAll(java.util.List.of(roles));
        return user;
    }
}