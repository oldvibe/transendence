package ma.wcupatlas.modules.auth.security;

import java.util.UUID;

/** Every sign-in of this account stopped being valid: disabled, deleted, or the password changed. */
public record SignInsEndedEvent(UUID userId) {
}
