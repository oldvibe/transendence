package ma.wcupatlas.modules.chat.controller;

import java.util.List;
import ma.wcupatlas.modules.chat.dto.ChatMessageResponse;
import ma.wcupatlas.modules.chat.presence.OnlineUserService;
import ma.wcupatlas.modules.chat.presence.PresenceEvent;
import ma.wcupatlas.modules.chat.service.ChatService;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.pagination.WebPageables;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;


@RestController
@RequestMapping("/api/v1/chat")
public class ChatController 
{

    private final ChatService chatService;
    private final OnlineUserService onlineUsers;

    public ChatController(ChatService chatService, OnlineUserService onlineUsers)
    {
        this.chatService = chatService;
        this.onlineUsers = onlineUsers;
    }


    @GetMapping("/global/messages")
    public PageResponse<ChatMessageResponse> globalHistory( @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) 
    {
        return chatService.history(WebPageables.of(page, size, null));
    }

    
    @GetMapping("/global/online")
    public List<PresenceEvent> globalOnline()
    {
        return onlineUsers.onlineUsers();
    }
}
