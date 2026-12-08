package ma.wcupatlas.modules.chat.controller;

import ma.wcupatlas.modules.chat.dto.ChatMessageResponse;
import ma.wcupatlas.modules.chat.service.ChatService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST access to the shared global chat. The route requires authentication
 * (protected by {@code SecurityConfig}); it never takes a conversation id
 * because there is exactly one global conversation.
 */
@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    /**
     * Paginated global chat history, oldest message first. Paging follows the
     * shared contract: {@code page} defaults to 0 and {@code size} is clamped
     * to 1–100.
     */
    @GetMapping("/global/messages")
    public PageResponse<ChatMessageResponse> globalHistory(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return chatService.history(WebPageables.of(page, size, null));
    }
}
