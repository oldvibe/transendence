package ma.wcupatlas.modules.chat.controller;

import jakarta.validation.Valid;
import java.security.Principal;
import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.chat.dto.ChatMessageRequest;
import ma.wcupatlas.modules.chat.dto.ChatMessageResponse;
import ma.wcupatlas.modules.chat.service.ChatService;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

/**
 * Real-time entry point of the shared global chat. Clients send to
 * {@code /app/chat/global} and every subscriber of {@code /topic/global-chat}
 * receives the persisted message broadcast by the server.
 *
 * <p>{@link SendTo} publishes the method's return value only after the method
 * completes, so the message is guaranteed to be in PostgreSQL before it is
 * broadcast. The sender is never read from the payload: it comes from the
 * authenticated STOMP session set by
 * {@code SessionStompAuthenticationInterceptor}.
 */
@Controller
public class ChatWebSocketController {

    private final ChatService chatService;

    public ChatWebSocketController(ChatService chatService) {
        this.chatService = chatService;
    }

    @MessageMapping("/chat/global")
    @SendTo("/topic/global-chat")
    public ChatMessageResponse send(
        @Valid @Payload ChatMessageRequest request,
        Principal principal
    ) {
        return chatService.send(senderId(principal), request);
    }

    private static UUID senderId(Principal principal) {
        if (principal instanceof Authentication authentication
            && authentication.getPrincipal() instanceof UserPrincipal userPrincipal) {
            return userPrincipal.userId();
        }
        throw new AccessDeniedException("Please sign in to continue.");
    }
}
