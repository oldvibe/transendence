package ma.wcupatlas.modules.chat.controller;

import java.security.Principal;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.chat.dto.ChatDtos;
import ma.wcupatlas.modules.chat.service.ChatService;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
public class ChatWebSocketController {

    private final ChatService chat;
    private final SimpMessagingTemplate broker;

    public ChatWebSocketController(
        ChatService chat,
        SimpMessagingTemplate broker
    ) {
        this.chat = chat;
        this.broker = broker;
    }

    @MessageMapping("/channels/{channelId}/messages")
    public void send(
        @DestinationVariable java.util.UUID channelId,
        ChatDtos.Send request,
        Principal principal
    ) {
        if (
            !(principal instanceof Authentication authentication) ||
            !(authentication.getPrincipal() instanceof UserPrincipal user)
        ) throw new org.springframework.security.access.AccessDeniedException(
            "Authentication required"
        );
        ChatDtos.Message message = chat.send(user.userId(), channelId, request);
        broker.convertAndSend("/topic/channels/" + channelId, message);
    }
}
