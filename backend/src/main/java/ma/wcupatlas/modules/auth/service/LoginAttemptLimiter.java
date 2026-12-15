package ma.wcupatlas.modules.auth.service;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.LocalizedMessage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * Slows down password guessing: a few attempts per email and client address, then a pause.
 *
 * <p>Unknown emails are counted as well, otherwise the limit itself would tell which accounts
 * exist. Counts live in memory, so they restart with the server and are not shared between
 * several servers.
 */
@Component
public class LoginAttemptLimiter {

    public static final int MAX_ATTEMPTS = 5;
    static final Duration WINDOW = Duration.ofMinutes(5);
    private static final int MAX_ENTRIES = 10_000;

    private final InstantSource clock;
    private final Map<Key, Attempts> attempts = new LinkedHashMap<>() {
        /** Drops the oldest entry, so made-up emails cannot fill the memory. */
        @Override
        protected boolean removeEldestEntry(Map.Entry<Key, Attempts> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    @Autowired
    public LoginAttemptLimiter() {
        this(InstantSource.system());
    }

    LoginAttemptLimiter(InstantSource clock) {
        this.clock = clock;
    }

    /** Counts the attempt before the password is checked, so parallel requests cannot pass together. */
    public synchronized void begin(String email, String ipAddress) {
        Key key = Key.of(email, ipAddress);
        Instant now = clock.instant();
        Attempts current = attempts.get(key);
        if (current == null || !now.isBefore(current.expiresAt())) {
            attempts.remove(key);
            attempts.put(key, new Attempts(1, now.plus(WINDOW)));
            return;
        }
        if (current.count() >= MAX_ATTEMPTS) {
            throw new BusinessException(ErrorCode.TOO_MANY_LOGIN_ATTEMPTS,
                LocalizedMessage.of("error.auth.tooManyLoginAttempts"));
        }
        attempts.put(key, new Attempts(current.count() + 1, current.expiresAt()));
    }

    public synchronized void succeeded(String email, String ipAddress) {
        attempts.remove(Key.of(email, ipAddress));
    }

    private record Key(String email, String ipAddress) {
        static Key of(String email, String ipAddress) {
            return new Key(email.trim().toLowerCase(Locale.ROOT), ipAddress);
        }
    }

    private record Attempts(int count, Instant expiresAt) {
    }
}
