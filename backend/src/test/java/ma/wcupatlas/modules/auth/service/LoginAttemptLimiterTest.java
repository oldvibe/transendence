package ma.wcupatlas.modules.auth.service;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.junit.jupiter.api.Test;

class LoginAttemptLimiterTest {

    private final AtomicReference<Instant> now = new AtomicReference<>(Instant.parse("2026-12-15T12:00:00Z"));
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(now::get);

    @Test
    void blocksAfterTheLimitAndAllowsAgainLater() {
        fail("alice@example.com", "10.0.0.1");

        assertBlocked(" ALICE@example.com", "10.0.0.1");

        now.updateAndGet(time -> time.plus(LoginAttemptLimiter.WINDOW).plus(Duration.ofSeconds(1)));
        assertThatCode(() -> limiter.begin("alice@example.com", "10.0.0.1")).doesNotThrowAnyException();
    }

    @Test
    void aBlockedAddressDoesNotBlockTheOwnerElsewhere() {
        fail("alice@example.com", "10.0.0.1");

        assertThatCode(() -> limiter.begin("alice@example.com", "10.0.0.2")).doesNotThrowAnyException();
    }

    @Test
    void aSuccessfulLoginStartsTheCountAgain() {
        for (int attempt = 1; attempt < LoginAttemptLimiter.MAX_ATTEMPTS; attempt++) {
            limiter.begin("alice@example.com", "10.0.0.1");
        }
        limiter.succeeded("alice@example.com", "10.0.0.1");

        fail("alice@example.com", "10.0.0.1");
        assertBlocked("alice@example.com", "10.0.0.1");
    }

    private void fail(String email, String ipAddress) {
        for (int attempt = 1; attempt <= LoginAttemptLimiter.MAX_ATTEMPTS; attempt++) {
            limiter.begin(email, ipAddress);
        }
    }

    private void assertBlocked(String email, String ipAddress) {
        assertThatThrownBy(() -> limiter.begin(email, ipAddress))
            .isInstanceOf(BusinessException.class)
            .extracting("code")
            .isEqualTo(ErrorCode.TOO_MANY_LOGIN_ATTEMPTS);
    }
}
