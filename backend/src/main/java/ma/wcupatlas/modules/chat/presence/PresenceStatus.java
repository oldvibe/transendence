package ma.wcupatlas.modules.chat.presence;

/**
 * Presence of a user in the global chat, as broadcast to every subscriber of
 * {@link OnlineUserService#PRESENCE_TOPIC}.
 */
public enum PresenceStatus {
    ONLINE,
    OFFLINE
}
