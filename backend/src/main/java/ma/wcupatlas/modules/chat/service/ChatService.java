package ma.wcupatlas.modules.chat.service;

import java.util.*;
import ma.wcupatlas.modules.chat.dto.ChatDtos;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import ma.wcupatlas.modules.chat.repository.ChatMessageRepository;
import ma.wcupatlas.modules.community.repository.*;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class ChatService {

    private final ChatMessageRepository messages;
    private final CommunityChannelRepository channels;
    private final CommunityMemberRepository members;
    private final UserRepository users;

    public ChatService(
        ChatMessageRepository messages,
        CommunityChannelRepository channels,
        CommunityMemberRepository members,
        UserRepository users
    ) {
        this.messages = messages;
        this.channels = channels;
        this.members = members;
        this.users = users;
    }

    public ChatDtos.Message send(UUID user, UUID channel, ChatDtos.Send r) {
        requireJoined(user, channel);
        ChatMessage m = new ChatMessage();
        m.setChannel(channels.getReferenceById(channel));
        m.setAuthor(users.getReferenceById(user));
        m.setBody(r.body().trim());
        return dto(messages.save(m));
    }

    @Transactional(readOnly = true)
    public PageResponse<ChatDtos.Message> history(
        UUID user,
        UUID channel,
        Pageable page
    ) {
        requireJoined(user, channel);
        return PageResponse.from(
            messages.findByChannelId(channel, page).map(this::dto)
        );
    }

    private void requireJoined(UUID user, UUID channel) {
        if (!channels.existsById(channel)) throw new ResourceNotFoundException(
            "Channel",
            channel
        );
        if (
            !members.existsByIdChannelIdAndIdUserId(channel, user)
        ) throw new ForbiddenException("Join the channel before chatting");
    }

    private ChatDtos.Message dto(ChatMessage m) {
        return new ChatDtos.Message(
            m.getId(),
            m.getChannel().getId(),
            m.getAuthor().getId(),
            m.getAuthor().getDisplayName(),
            m.getBody(),
            m.getCreatedAt()
        );
    }
}
