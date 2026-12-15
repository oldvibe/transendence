package ma.wcupatlas.modules.friend.dto;

import java.time.OffsetDateTime;
import java.util.UUID;
import ma.wcupatlas.modules.friend.entity.Friend;
import ma.wcupatlas.modules.friend.entity.FriendStatus;
import ma.wcupatlas.modules.user.entity.User;

/**
 * Wire representations for the friend API. JPA entities are never returned
 * directly, so account-internal fields such as the email, password hash and
 * two-factor secret never reach a client.
 */
public final class FriendDtos 
{

    private FriendDtos() {}

    public record FriendUserSummary(
        UUID id,
        String displayName,
        String image,
        boolean anonymous
    ) 
    {
        public static FriendUserSummary from(User user) 
        {
            return new FriendUserSummary(
                user.getId(),
                user.getDisplayName(),
                user.getImage(),
                user.isAnonymous()
            );
        }
    }


    public record FriendResponse(
        UUID id,
        String displayName,
        String image,
        boolean anonymous,
        OffsetDateTime createdAt
    ) 
    {
        public static FriendResponse from(Friend friendship, UUID viewerId) 
        {
            User friend = friendship.getRequester().getId().equals(viewerId)? friendship.getAddressee(): friendship.getRequester();
            return new FriendResponse(
                friend.getId(),
                friend.getDisplayName(),
                friend.getImage(),
                friend.isAnonymous(),
                friendship.getCreatedAt()
            );
        }
    }


    public record FriendRequestResponse(
        UUID id,
        FriendUserSummary requester,
        FriendUserSummary addressee,
        FriendStatus status,
        OffsetDateTime createdAt,
        OffsetDateTime updatedAt
    ) 
    {
        public static FriendRequestResponse from(Friend request)
        {
            return new FriendRequestResponse(
                request.getId(),
                FriendUserSummary.from(request.getRequester()),
                FriendUserSummary.from(request.getAddressee()),
                request.getStatus(),
                request.getCreatedAt(),
                request.getUpdatedAt()
            );
        }
    }
}
