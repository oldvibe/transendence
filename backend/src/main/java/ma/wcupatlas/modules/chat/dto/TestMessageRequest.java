package ma.wcupatlas.modules.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload a client sends to the STOMP application destination
 * {@code /app/test}. The server broadcasts it back to every subscriber of
 * {@code /topic/test}.
 */
public record TestMessageRequest(
		@NotBlank(message = "Enter a sender name.") @Size(max = 80, message = "Keep the sender name at 80 characters or fewer.") String sender,
		@NotBlank(message = "Enter a message before sending.") @Size(max = 2000, message = "Keep the message at 2000 characters or fewer.") String content) {
}
