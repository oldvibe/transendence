package ma.wcupatlas.modules.friend.entity;

/**
 * Lifecycle of a friendship: a request starts {@code PENDING} and becomes
 * {@code ACCEPTED} once the addressee agrees to it.
 */
public enum FriendStatus {
    PENDING,
    ACCEPTED
}
