package ma.wcupatlas.modules.auth.security;

import java.nio.charset.StandardCharsets;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.LocalizedMessage;

/** Password checks that depend on how passwords are hashed. */
public final class PasswordRules {

    /** BCrypt reads at most 72 bytes, and Spring's encoder refuses longer input. */
    private static final int MAX_BYTES = 72;

    private PasswordRules() {
    }

    /** Counts UTF-8 bytes, not characters: an Arabic letter takes two bytes. */
    public static void requireHashable(String password) {
        if (password.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            throw new BusinessException(ErrorCode.PASSWORD_TOO_LONG,
                LocalizedMessage.of("error.auth.passwordTooLong"));
        }
    }
}
