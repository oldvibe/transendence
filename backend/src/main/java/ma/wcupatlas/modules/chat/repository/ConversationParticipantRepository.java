package ma.wcupatlas.modules.chat.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.chat.entity.ConversationParticipant;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface ConversationParticipantRepository
    extends JpaRepository<ConversationParticipant, UUID>
{
    List<ConversationParticipant> findByConversationId(UUID conversationId);

    Optional<ConversationParticipant> findByConversationIdAndUserId(
        UUID conversationId,
        UUID userId
    );

    boolean existsByConversationIdAndUserId(
        UUID conversationId,
        UUID userId
    );

    long countByConversationId(UUID conversationId);

    @Transactional
    void deleteByConversationIdAndUserId(UUID conversationId, UUID userId);
}
