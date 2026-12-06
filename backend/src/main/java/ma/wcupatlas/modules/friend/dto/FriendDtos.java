package ma.wcupatlas.modules.friend.dto;

import java.time.OffsetDateTime;
import java.util.UUID;
import ma.wcupatlas.modules.friend.entity.Friend;
import ma.wcupatlas.modules.user.entity.User;

/**
 * Wire representations for the friend API. JPA entities are never returned
 * directly, so account-internal fields such as the email, password hash and
 * two-factor secret never reach a client.
 */
public final class FriendDtos {

    private FriendDtos() {}

    /**
     * The other user of an accepted friendship, plus when the friendship was
     * created.
     */
    public record FriendResponse(
        UUID id,
        String displayName,
        String image,
        boolean anonymous,
        OffsetDateTime createdAt
    ) {
        /** Maps a friendship row to the friend of {@code viewerId}. */
        public static FriendResponse from(Friend friendship, UUID viewerId) {
            User friend = friendship.getRequester().getId().equals(viewerId)
                ? friendship.getAddressee()
                : friendship.getRequester();
            return new FriendResponse(
                friend.getId(),
                friend.getDisplayName(),
                friend.getImage(),
                friend.isAnonymous(),
                friendship.getCreatedAt()
            );
        }
    }
}
