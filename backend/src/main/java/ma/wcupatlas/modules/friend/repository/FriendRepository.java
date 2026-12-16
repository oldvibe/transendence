package ma.wcupatlas.modules.friend.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.friend.entity.Friend;
import ma.wcupatlas.modules.friend.entity.FriendStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FriendRepository extends JpaRepository<Friend, UUID> 
{

    @EntityGraph(attributePaths = { "requester", "addressee" })
    Optional<Friend> findByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(
        UUID requesterId,
        UUID addresseeId,
        UUID reverseRequesterId,
        UUID reverseAddresseeId
    );

    @EntityGraph(attributePaths = { "requester", "addressee" })
    List<Friend> findByStatusAndRequesterIdOrStatusAndAddresseeIdOrderByCreatedAtDesc(
        FriendStatus requesterStatus,
        UUID requesterId,
        FriendStatus addresseeStatus,
        UUID addresseeId
    );


    @EntityGraph(attributePaths = { "requester", "addressee" })
    Optional<Friend> findByIdAndAddresseeId(UUID id, UUID addresseeId);

    /** Requests received by a user in the given state, newest first. */
    @EntityGraph(attributePaths = { "requester", "addressee" })
    List<Friend> findByAddresseeIdAndStatusOrderByCreatedAtDesc(UUID addresseeId, FriendStatus status);

    /** Requests sent by a user in the given state, newest first. */
    @EntityGraph(attributePaths = { "requester", "addressee" })
    List<Friend> findByRequesterIdAndStatusOrderByCreatedAtDesc(UUID requesterId, FriendStatus status);
}
