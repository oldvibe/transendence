package ma.wcupatlas.modules.chat.presence;

import java.util.UUID;

/**
 * Broadcast when a user enters or leaves the global chat. Nothing here is
 * persisted: presence only exists while the user's WebSocket sessions are
 * open, so the server is the only source of truth.
 */
public record PresenceEvent(
    UUID userId,
    String displayName,
    PresenceStatus status
) {
}
