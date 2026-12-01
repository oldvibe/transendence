package ma.wcupatlas.modules.chat.controller;

import jakarta.validation.Valid;
import java.util.*;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.chat.dto.ChatDtos;
import ma.wcupatlas.modules.chat.service.ChatService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ChatService service;

    public ChatController(ChatService service) {
        this.service = service;
    }

    @GetMapping("/channels/{channelId}/messages")
    public PageResponse<ChatDtos.Message> history(
        @AuthenticationPrincipal UserPrincipal p,
        @PathVariable UUID channelId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return service.history(
            p.userId(),
            channelId,
            WebPageables.of(page, size, null)
        );
    }

    @PostMapping("/channels/{channelId}/messages")
    @ResponseStatus(HttpStatus.CREATED)
    public ChatDtos.Message send(
        @AuthenticationPrincipal UserPrincipal p,
        @PathVariable UUID channelId,
        @Valid @RequestBody ChatDtos.Send r
    ) {
        return service.send(p.userId(), channelId, r);
    }
}
