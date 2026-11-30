package ma.wcupatlas.modules.chat.dto;

import java.time.Instant;

/**
 * Broadcast payload published by the server on {@code /topic/test} after a
 * message arrives at {@code /app/test}. Every connected subscriber receives
 * the same instance, which is what makes the exchange testable with two
 * clients.
 */
public record TestMessageResponse(String sender, String content, Instant timestamp) {
}
