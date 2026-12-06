package ma.wcupatlas.modules.friend.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.friend.entity.Friend;
import ma.wcupatlas.modules.friend.entity.FriendStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FriendRepository extends JpaRepository<Friend, UUID> {

    /**
     * Finds the friendship between two users regardless of who sent the
     * request, so callers do not need to know the direction. Call it with
     * {@code (userId, otherUserId, otherUserId, userId)}.
     */
    @EntityGraph(attributePaths = { "requester", "addressee" })
    Optional<Friend> findByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
        UUID requesterId,
        UUID addresseeId,
        UUID reverseRequesterId,
        UUID reverseAddresseeId
    );

    /**
     * Checks whether a friendship row already exists in either direction.
     * Call it with
     * {@code (userId, otherUserId, otherUserId, userId)}.
     */
    boolean existsByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
        UUID requesterId,
        UUID addresseeId,
        UUID reverseRequesterId,
        UUID reverseAddresseeId
    );

    /**
     * Lists every friendship of a user in the given state, newest first.
     */
    @EntityGraph(attributePaths = { "requester", "addressee" })
    List<Friend> findByStatusAndRequesterIdOrStatusAndAddresseeIdOrderByCreatedAtDesc(
        FriendStatus requesterStatus,
        UUID requesterId,
        FriendStatus addresseeStatus,
        UUID addresseeId
    );

    @EntityGraph(attributePaths = { "requester", "addressee" })
    List<Friend> findByAddresseeIdAndStatus(
        UUID addresseeId, FriendStatus status
    );

    @EntityGraph(attributePaths = { "requester", "addressee" })
    List<Friend> findByRequesterIdAndStatus(
        UUID requesterId, FriendStatus status
    );
}
