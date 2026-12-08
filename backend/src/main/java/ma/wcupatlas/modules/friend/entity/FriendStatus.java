package ma.wcupatlas.modules.friend.entity;

/**
 * Lifecycle of a friendship. A request starts {@code PENDING}, becomes
 * {@code ACCEPTED} when the addressee agrees to it, or {@code REJECTED} when
 * the addressee declines it. Only an {@code ACCEPTED} row is a friendship.
 */
public enum FriendStatus {
    PENDING,
    ACCEPTED,
    REJECTED
}
