package ma.wcupatlas.modules.chat.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

public record ChatMessageResponse(
		UUID id,
		UUID conversationId,
		UUID senderId,
		String senderName,
		String content,
		OffsetDateTime createdAt) {
}
