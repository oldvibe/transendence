package ma.wcupatlas.modules.friend.service;

import java.util.List;
import java.util.UUID;
import ma.wcupatlas.modules.friend.entity.Friend;
import ma.wcupatlas.modules.friend.entity.FriendStatus;
import ma.wcupatlas.modules.friend.repository.FriendRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Manages friendships between users. A friendship is one row between a pair of
 * users, so every operation addresses the other user and works regardless of
 * who originally sent the request.
 */
@Service
@Transactional
public class FriendService {

    private final FriendRepository friends;
    private final UserRepository users;

    public FriendService(FriendRepository friends, UserRepository users) {
        this.friends = friends;
        this.users = users;
    }

    /**
     * Returns a user's friends, newest first. Only accepted friendships count
     * as friends; pending requests are listed separately.
     */
    @Transactional(readOnly = true)
    public List<Friend> getFriends(UUID userId) {
        return friends.findByStatusAndRequesterIdOrStatusAndAddresseeIdOrderByCreatedAtDesc(
            FriendStatus.ACCEPTED,
            userId,
            FriendStatus.ACCEPTED,
            userId
        );
    }

    /**
     * Creates an accepted friendship between two distinct users. Adding an
     * existing friend in either direction is rejected.
     */
    public Friend addFriend(UUID userId, UUID friendId) {
        if (userId.equals(friendId)) throw new BusinessException(
            "friendId: must not be the current user"
        );
        if (
            friends.existsByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
                userId,
                friendId,
                friendId,
                userId
            )
        ) throw new ConflictException("friendId: already a friend");

        User requester = users
            .findById(userId)
            .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        User addressee = users
            .findById(friendId)
            .orElseThrow(() -> new ResourceNotFoundException("User", friendId));

        Friend friend = new Friend();
        friend.setRequester(requester);
        friend.setAddressee(addressee);
        friend.setStatus(FriendStatus.ACCEPTED);
        return friends.save(friend);
    }

    /**
     * Removes the friendship between two users, whichever direction it was
     * created in.
     */
    public void removeFriend(UUID userId, UUID friendId) {
        Friend friend = friends
            .findByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
                userId,
                friendId,
                friendId,
                userId
            )
            .orElseThrow(() -> new ResourceNotFoundException("Friend", friendId));
        friends.delete(friend);
    }
}
