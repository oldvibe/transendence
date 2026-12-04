package ma.wcupatlas.modules.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Payload a client sends to the STOMP application destination
 * {@code /app/test}. The server broadcasts it back to every subscriber of
 * {@code /topic/test}.
 */
public record TestMessageRequest(
		@NotBlank(message = "sender: must not be blank") @Size(max = 80, message = "sender: size must be at most 80") String sender,
		@NotBlank(message = "content: must not be blank") @Size(max = 2000, message = "content: size must be at most 2000") String content) {
}
