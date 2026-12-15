package ma.wcupatlas.modules.chat.presence;

import java.util.UUID;

public record PresenceEvent(
    UUID userId,
    String displayName,
    PresenceStatus status
) {
}
