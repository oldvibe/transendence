package ma.wcupatlas.modules.chat.repository;

import java.util.UUID;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> 
{

    /**
     * Lists the messages of one conversation, fetching the sender in the same
     * query so rendering a page does not trigger an N+1 lookup.
     */
    @EntityGraph(attributePaths = "sender")
    Page<ChatMessage> findByConversationIdAndDeletedAtIsNull(UUID conversationId, Pageable pageable);

    @Query("""
        select message from ChatMessage message
        where :hidden is null
           or (:hidden = true and message.deletedAt is not null)
           or (:hidden = false and message.deletedAt is null)
        """)
    @EntityGraph(attributePaths = "sender")
    Page<ChatMessage> findForModeration(@Param("hidden") Boolean hidden, Pageable pageable);
}
