package ma.wcupatlas.modules.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload a client sends to post a chat message. The sender is resolved from
 * the authenticated user, so it is not part of the request.
 */
public record ChatMessageRequest(
		@NotBlank(message = "content: must not be blank") @Size(max = 2000, message = "content: size must be at most 2000") String content) {
}
