package ma.wcupatlas.modules.chat.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.chat.entity.Conversation;
import ma.wcupatlas.modules.chat.entity.ConversationType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<Conversation, UUID> 
{

    /**
     * Loads a conversation together with the participants (and their users) so
     * access checks and conversation views do not trigger N+1 queries.
     */
    @Override
    @EntityGraph(attributePaths = { "createdBy", "participants", "participants.user" })
    Optional<Conversation> findById(UUID id);

    /**
     * Resolves the single shared global conversation. A partial unique index
     * guarantees at most one GLOBAL row exists.
     */
    Optional<Conversation> findFirstByType(ConversationType type);

    /**
     * Lists every conversation a user takes part in, newest first.
     */
    @EntityGraph(attributePaths = { "createdBy", "participants", "participants.user" })
    @Query("""
        select distinct c
        from Conversation c
        join c.participants p
        where p.user.id = :userId
        order by c.updatedAt desc, c.createdAt desc
        """)
    List<Conversation> findByParticipantUserId(@Param("userId") UUID userId);
}
