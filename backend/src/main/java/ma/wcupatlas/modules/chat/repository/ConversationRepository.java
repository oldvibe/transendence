package ma.wcupatlas.modules.chat.repository;

import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.chat.entity.Conversation;
import ma.wcupatlas.modules.chat.entity.ConversationType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ConversationRepository extends JpaRepository<Conversation, UUID>
{
    Optional<Conversation> findFirstByType(ConversationType type);
}
