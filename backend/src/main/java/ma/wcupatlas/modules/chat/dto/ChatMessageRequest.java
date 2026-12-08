package ma.wcupatlas.modules.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload a client sends to post a chat message. The sender is resolved from
 * the authenticated user, so it is not part of the request.
 */
public record ChatMessageRequest(
		@NotBlank(message = "Enter a message before sending.") @Size(max = 2000, message = "Keep the message at 2000 characters or fewer.") String content) {
}
