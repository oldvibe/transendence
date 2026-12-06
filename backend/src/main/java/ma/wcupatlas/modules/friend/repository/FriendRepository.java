package ma.wcupatlas.modules.friend.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.friend.entity.Friend;
import ma.wcupatlas.modules.friend.entity.FriendStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FriendRepository extends JpaRepository<Friend, UUID> {

    /**
     * Finds the friendship between two users regardless of who sent the
     * request, so callers do not need to know the direction.
     */
    @EntityGraph(attributePaths = { "requester", "addressee" })
    @Query("""
        select f
        from Friend f
        where (f.requester.id = :userId and f.addressee.id = :otherUserId)
           or (f.requester.id = :otherUserId and f.addressee.id = :userId)
        """)
    Optional<Friend> findBetweenUsers(
        @Param("userId") UUID userId,
        @Param("otherUserId") UUID otherUserId
    );

    /**
     * Checks whether a friendship row already exists in either direction.
     */
    @Query("""
        select count(f) > 0
        from Friend f
        where (f.requester.id = :userId and f.addressee.id = :otherUserId)
           or (f.requester.id = :otherUserId and f.addressee.id = :userId)
        """)
    boolean existsBetweenUsers(
        @Param("userId") UUID userId,
        @Param("otherUserId") UUID otherUserId
    );

    /**
     * Lists every friendship of a user in the given state, newest first.
     */
    @EntityGraph(attributePaths = { "requester", "addressee" })
    @Query("""
        select f
        from Friend f
        where f.status = :status
          and (f.requester.id = :userId or f.addressee.id = :userId)
        order by f.createdAt desc
        """)
    List<Friend> findAllForUser(
        @Param("userId") UUID userId,
        @Param("status") FriendStatus status
    );

    /**
     * Lists requests a user has received, typically pending ones.
     */
    @EntityGraph(attributePaths = { "requester", "addressee" })
    List<Friend> findByAddresseeIdAndStatus(UUID addresseeId, FriendStatus status);

    /**
     * Lists requests a user has sent, typically pending ones.
     */
    @EntityGraph(attributePaths = { "requester", "addressee" })
    List<Friend> findByRequesterIdAndStatus(UUID requesterId, FriendStatus status);
}
