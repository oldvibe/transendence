package ma.wcupatlas.modules.chat.service;

import java.util.UUID;
import ma.wcupatlas.modules.chat.dto.ChatMessageRequest;
import ma.wcupatlas.modules.chat.dto.ChatMessageResponse;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import ma.wcupatlas.modules.chat.entity.Conversation;
import ma.wcupatlas.modules.chat.repository.ChatMessageRepository;
import ma.wcupatlas.modules.chat.repository.ConversationParticipantRepository;
import ma.wcupatlas.modules.chat.repository.ConversationRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ForbiddenException;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Persists chat messages and serves them back to conversation participants.
 * Both writing and reading require membership of the target conversation, so
 * knowing a conversation id is never enough to access its messages.
 */
@Service
@Transactional
public class MessageService 
{

    private static final int MAX_CONTENT_LENGTH = 2000;

    private final ChatMessageRepository messages;
    private final ConversationRepository conversations;
    private final ConversationParticipantRepository participants;
    private final UserRepository users;

    public MessageService(
        ChatMessageRepository messages,
        ConversationRepository conversations,
        ConversationParticipantRepository participants,
        UserRepository users
    ) 
    {
        this.messages = messages;
        this.conversations = conversations;
        this.participants = participants;
        this.users = users;
    }

    /**
     * Validates the sender, persists the trimmed content and returns the
     * payload every subscriber of the conversation receives.
     */
    public ChatMessageResponse send(
        UUID senderId,
        UUID conversationId,
        ChatMessageRequest request
    ) 
    {
        Conversation conversation = conversations.findById(conversationId).orElseThrow(() -> new ResourceNotFoundException("Conversation", conversationId));
        requireParticipant(conversationId, senderId);

        String content = normalizeContent(request == null ? null : request.content());
        User sender = users.findById(senderId).orElseThrow(() -> new ResourceNotFoundException("User", senderId));

        ChatMessage message = new ChatMessage();
        message.setConversation(conversation);
        message.setSender(sender);
        message.setContent(content);
        return response(messages.save(message));
    }

    @Transactional(readOnly = true)
    public PageResponse<ChatMessageResponse> list(
        UUID userId,
        UUID conversationId,
        Pageable pageable
    ) 
    {
        if (!conversations.existsById(conversationId)) 
        {
            throw new ResourceNotFoundException("Conversation", conversationId);
        }
        requireParticipant(conversationId, userId);
        return PageResponse.from(
            messages.findByConversationIdAndDeletedAtIsNull(conversationId, chronological(pageable))
                .map(this::response)
        );
    }

    private void requireParticipant(UUID conversationId, UUID userId) 
    {
        if (!participants.existsByConversationIdAndUserId(conversationId, userId)) 
        {
            throw new ForbiddenException(ErrorCode.JOIN_CONVERSATION_REQUIRED,
                "You are not a participant in this conversation");
        }
    }

    /** Defaults to oldest-first, the natural reading order of a thread. */
    private static Pageable chronological(Pageable pageable) 
    {
        if (pageable.getSort().isSorted()) 
        {
            return pageable;
        }
        return PageRequest.of(
            pageable.getPageNumber(),
            pageable.getPageSize(),
            Sort.by(Sort.Direction.ASC, "createdAt")
        );
    }

    private static String normalizeContent(String content) 
    {
        if (content == null || content.isBlank())
        {
            throw new BusinessException(ErrorCode.MISSING_FIELDS, "Enter a message before sending.");
        }
        String trimmed = content.trim();
        if (trimmed.length() > MAX_CONTENT_LENGTH) 
        {
            throw new BusinessException(
                ErrorCode.MESSAGE_TOO_LONG,
                "Keep the message at " + MAX_CONTENT_LENGTH + " characters or fewer."
            );
        }
        return trimmed;
    }

    private ChatMessageResponse response(ChatMessage message) 
    {
        User sender = message.getSender();
        return new ChatMessageResponse(
            message.getId(),
            message.getConversation().getId(),
            sender.getId(),
            sender.getDisplayName(),
            message.getContent(),
            message.getCreatedAt()
        );
    }
}
