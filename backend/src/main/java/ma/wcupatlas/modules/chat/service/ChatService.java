package ma.wcupatlas.modules.chat.service;

import java.util.UUID;
import ma.wcupatlas.modules.chat.dto.ChatMessageRequest;
import ma.wcupatlas.modules.chat.dto.ChatMessageResponse;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import ma.wcupatlas.modules.chat.entity.Conversation;
import ma.wcupatlas.modules.chat.entity.ConversationType;
import ma.wcupatlas.modules.chat.repository.ChatMessageRepository;
import ma.wcupatlas.modules.chat.repository.ConversationRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * The one shared global chat thread. Unlike {@link MessageService}, which
 * scopes every read and write to conversation participants, the global
 * conversation is open to every authenticated user: authentication alone is
 * the access rule. All users therefore read and write the same conversation.
 */
@Service
@Transactional
public class ChatService {

    private static final int MAX_CONTENT_LENGTH = 2000;
    private static final String GLOBAL_CONVERSATION_TITLE = "Global chat";

    private final ChatMessageRepository messages;
    private final ConversationRepository conversations;
    private final UserRepository users;

    public ChatService(
        ChatMessageRepository messages,
        ConversationRepository conversations,
        UserRepository users
    ) {
        this.messages = messages;
        this.conversations = conversations;
        this.users = users;
    }

    /**
     * Returns one page of the global thread, oldest-first so history reads as
     * a conversation. Resolves (and on an empty schema initializes) the
     * singleton conversation, never accepting a conversation id from clients.
     */
    public PageResponse<ChatMessageResponse> history(Pageable pageable) {
        Conversation conversation = globalConversation();
        return PageResponse.from(
            messages.findByConversationIdAndDeletedAtIsNull(conversation.getId(), chronological(pageable))
                .map(this::response)
        );
    }

    /**
     * Validates the sender and content, persists the message in the global
     * conversation and returns the payload that is broadcast to every client.
     */
    public ChatMessageResponse send(UUID senderId, ChatMessageRequest request) {
        String content = normalizeContent(request == null ? null : request.content());
        User sender = users.findById(senderId)
            .orElseThrow(() -> new ResourceNotFoundException("User", senderId));

        ChatMessage message = new ChatMessage();
        message.setConversation(globalConversation());
        message.setSender(sender);
        message.setContent(content);
        return response(messages.save(message));
    }

    /**
     * Finds the shared conversation by type. The Flyway migration seeds it for
     * deployed schemas; lazily creating it keeps tests and empty environments
     * working, and the partial unique index rejects a second GLOBAL row.
     */
    private Conversation globalConversation() {
        return conversations.findFirstByType(ConversationType.GLOBAL)
            .orElseGet(() -> conversations.save(newGlobalConversation()));
    }

    private static Conversation newGlobalConversation() {
        Conversation conversation = new Conversation();
        conversation.setType(ConversationType.GLOBAL);
        conversation.setTitle(GLOBAL_CONVERSATION_TITLE);
        return conversation;
    }

    /** Defaults to oldest-first, the natural reading order of a thread. */
    private static Pageable chronological(Pageable pageable) {
        if (pageable.getSort().isSorted()) {
            return pageable;
        }
        return PageRequest.of(
            pageable.getPageNumber(),
            pageable.getPageSize(),
            Sort.by(Sort.Direction.ASC, "createdAt")
        );
    }

    private static String normalizeContent(String content) {
        if (content == null || content.isBlank()) {
            throw new BusinessException(ErrorCode.MISSING_FIELDS, "Enter a message before sending.");
        }
        String trimmed = content.trim();
        if (trimmed.length() > MAX_CONTENT_LENGTH) {
            throw new BusinessException(
                ErrorCode.MESSAGE_TOO_LONG,
                "Keep the message at " + MAX_CONTENT_LENGTH + " characters or fewer."
            );
        }
        return trimmed;
    }

    private ChatMessageResponse response(ChatMessage message) {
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
