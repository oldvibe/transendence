package ma.wcupatlas.modules.chat.repository;

import java.util.UUID;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {
}
