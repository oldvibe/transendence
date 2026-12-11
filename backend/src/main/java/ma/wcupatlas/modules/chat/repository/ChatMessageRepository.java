package ma.wcupatlas.modules.chat.repository;

import java.util.UUID;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> 
{

    /**
     * Lists the messages of one conversation, fetching the sender in the same
     * query so rendering a page does not trigger an N+1 lookup.
     */
    @EntityGraph(attributePaths = "sender")
    Page<ChatMessage> findByConversationId(UUID conversationId, Pageable pageable);
}
