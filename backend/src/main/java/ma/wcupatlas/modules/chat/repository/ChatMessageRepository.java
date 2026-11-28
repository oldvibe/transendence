package ma.wcupatlas.modules.chat.repository;

import java.util.*;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.*;

public interface ChatMessageRepository
    extends JpaRepository<ChatMessage, UUID>
{
    @EntityGraph(attributePaths = "author")
    Page<ChatMessage> findByChannelId(UUID channelId, Pageable p);
}
