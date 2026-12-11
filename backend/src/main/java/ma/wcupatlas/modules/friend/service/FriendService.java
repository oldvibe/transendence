package ma.wcupatlas.modules.friend.service;

import java.util.List;
import java.util.Optional;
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
 * Manages friend requests and friendships. A friendship is one row between a
 * pair of users: the {@code requester} sent it and the {@code addressee}
 * receives it. The row starts {@link FriendStatus#PENDING} and only becomes a
 * friendship once the addressee accepts it.
 *
 * <p>Every operation addresses the other user (or the request id) and derives
 * the acting user from the caller, so a user can only manage their own
 * requests and friendships.
 */
@Service
@Transactional
public class FriendService 
{

    /** Requests are listed as pending unless the caller asks for another state. */
    private static final FriendStatus DEFAULT_REQUEST_STATUS = FriendStatus.PENDING;

    private final FriendRepository friends;
    private final UserRepository users;

    public FriendService(FriendRepository friends, UserRepository users) 
    {
        this.friends = friends;
        this.users = users;
    }

    /**
     * Returns a user's friends, newest first. Only accepted friendships count
     * as friends; pending and rejected requests are listed separately.
     */
    @Transactional(readOnly = true)
    public List<Friend> getFriends(UUID userId) 
    {
        return friends.findByStatusAndRequesterIdOrStatusAndAddresseeIdOrderByCreatedAtDesc(
            FriendStatus.ACCEPTED,
            userId,
            FriendStatus.ACCEPTED,
            userId
        );
    }

    /**
     * Requests received by {@code userId} in {@code status} (pending when
     * {@code null}), newest first.
     */
    @Transactional(readOnly = true)
    public List<Friend> getReceivedRequests(UUID userId, FriendStatus status) 
    {
        return friends.findByAddresseeIdAndStatusOrderByCreatedAtDesc(userId,status == null ? DEFAULT_REQUEST_STATUS : status);
    }

    /**
     * Requests sent by {@code userId} in {@code status} (pending when
     * {@code null}), newest first.
     */
    @Transactional(readOnly = true)
    public List<Friend> getSentRequests(UUID userId, FriendStatus status)
    {
        return friends.findByRequesterIdAndStatusOrderByCreatedAtDesc(userId,status == null ? DEFAULT_REQUEST_STATUS : status);
    }

    /**
     * Creates a pending friend request from {@code requesterId} to
     * {@code addresseeId}. Sending to yourself, to a friend, or a second time
     * while a request is still pending is rejected. A previously rejected
     * request is reopened in the direction of the new sender instead of
     * creating a second row for the same pair.
     */
    public Friend sendRequest(UUID requesterId, UUID addresseeId) 
    {
        if (requesterId.equals(addresseeId)) throw new BusinessException( "userId: must not be the current user");

        User requester = requireUser(requesterId);
        User addressee = requireUser(addresseeId);

        Optional<Friend> existing = findBetween(requesterId, addresseeId);
        if (existing.isPresent()) 
        {
            Friend request = existing.get();
            if (request.getStatus() == FriendStatus.ACCEPTED)
            {
                throw new ConflictException("userId: already a friend");
            }
            if (request.getStatus() == FriendStatus.PENDING)
            {
                throw new ConflictException("userId: a friend request already exists");
            }
            request.setRequester(requester);
            request.setAddressee(addressee);
            request.setStatus(FriendStatus.PENDING);
            return friends.save(request);
        }

        Friend request = new Friend();
        request.setRequester(requester);
        request.setAddressee(addressee);
        request.setStatus(FriendStatus.PENDING);
        return friends.save(request);
    }

    /**
     * Accepts a pending request addressed to {@code userId}. Only the
     * addressee can accept it, and only while it is still pending.
     */
    public Friend acceptRequest(UUID userId, UUID requestId) 
    {
        Friend request = requireReceivedRequest(userId, requestId);
        if (request.getStatus() != FriendStatus.PENDING) 
        {
            throw new BusinessException("requestId: only a pending request can be accepted");
        }
        request.setStatus(FriendStatus.ACCEPTED);
        return friends.save(request);
    }

    /**
     * Rejects a pending request addressed to {@code userId}. Only the
     * addressee can reject it, and only while it is still pending.
     */
    public Friend rejectRequest(UUID userId, UUID requestId) 
    {
        Friend request = requireReceivedRequest(userId, requestId);
        if (request.getStatus() != FriendStatus.PENDING) 
        {
            throw new BusinessException("requestId: only a pending request can be rejected");
        }
        request.setStatus(FriendStatus.REJECTED);
        return friends.save(request);
    }

    /**
     * Removes an accepted friendship between two users, whichever direction it
     * was created in. Pending or rejected requests are not friendships, so
     * they are reported as not found.
     */
    public void removeFriend(UUID userId, UUID friendId) 
    {
        Friend friend = findBetween(userId, friendId)
            .filter(existing -> existing.getStatus() == FriendStatus.ACCEPTED)
            .orElseThrow(() -> new ResourceNotFoundException("Friend", friendId));
        friends.delete(friend);
    }

    private Optional<Friend> findBetween(UUID userId, UUID otherUserId) 
    {
        return friends.findByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
            userId,
            otherUserId,
            otherUserId,
            userId
        );
    }

    private Friend requireReceivedRequest(UUID userId, UUID requestId) 
    {
        return friends.findByIdAndAddresseeId(requestId, userId)
            .orElseThrow(() -> new ResourceNotFoundException("FriendRequest", requestId));
    }

    private User requireUser(UUID id) 
    {
        return users.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
    }
}
