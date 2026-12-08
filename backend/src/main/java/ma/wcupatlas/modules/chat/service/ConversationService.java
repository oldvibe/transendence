package ma.wcupatlas.modules.chat.service;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import ma.wcupatlas.modules.chat.dto.ChatDtos;
import ma.wcupatlas.modules.chat.entity.Conversation;
import ma.wcupatlas.modules.chat.entity.ConversationParticipant;
import ma.wcupatlas.modules.chat.entity.ConversationType;
import ma.wcupatlas.modules.chat.repository.ConversationParticipantRepository;
import ma.wcupatlas.modules.chat.repository.ConversationRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.ForbiddenException;
import ma.wcupatlas.shared.exception.ErrorCode;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Conversation lifecycle and membership. Every operation that exposes or
 * changes a conversation is scoped to one of its participants; only the
 * creator may remove other participants or delete the conversation.
 */
@Service
@Transactional
public class ConversationService {

    private final ConversationRepository conversations;
    private final ConversationParticipantRepository participants;
    private final UserRepository users;

    public ConversationService(
        ConversationRepository conversations,
        ConversationParticipantRepository participants,
        UserRepository users
    ) {
        this.conversations = conversations;
        this.participants = participants;
        this.users = users;
    }

    /**
     * Creates a conversation owned by {@code creatorId}. The creator joins
     * automatically; direct conversations need exactly one other participant.
     */
    public ChatDtos.ConversationResponse create(
        UUID creatorId,
        ChatDtos.CreateConversation request
    ) {
        if (request.type() == null) {
            throw new BusinessException(ErrorCode.INVALID_CONVERSATION_TYPE, "Choose a conversation type.");
        }
        if (request.type() == ConversationType.GLOBAL) {
            throw new BusinessException(ErrorCode.GLOBAL_CONVERSATION_EXISTS,
                "The global conversation already exists, so it can't be created again."
            );
        }
        User creator = requireUser(creatorId);
        Set<UUID> participantIds = new LinkedHashSet<>();
        if (request.participantIds() != null) {
            request.participantIds().stream()
                .filter(id -> id != null)
                .forEach(participantIds::add);
        }
        participantIds.remove(creatorId);

        if (request.type() == ConversationType.DIRECT && participantIds.size() != 1) {
            throw new BusinessException(ErrorCode.DIRECT_CONVERSATION_PARTICIPANTS_REQUIRED,
                "participantIds: a direct conversation requires exactly one other participant"
            );
        }
        if (request.type() == ConversationType.GROUP && participantIds.isEmpty()) {
            throw new BusinessException(ErrorCode.GROUP_CONVERSATION_PARTICIPANTS_REQUIRED,
                "participantIds: a group conversation requires at least one other participant"
            );
        }

        List<User> others = users.findAllById(participantIds);
        if (others.size() != participantIds.size()) {
            Set<UUID> found = others.stream().map(User::getId).collect(Collectors.toSet());
            UUID missing = participantIds.stream()
                .filter(id -> !found.contains(id))
                .findFirst()
                .orElseThrow();
            throw new ResourceNotFoundException("User", missing);
        }

        Conversation conversation = new Conversation();
        conversation.setType(request.type());
        conversation.setTitle(title(request.type(), request.title()));
        conversation.setCreatedBy(creator);
        conversation.addParticipant(participant(creator));
        others.forEach(user -> conversation.addParticipant(participant(user)));

        return response(conversations.save(conversation));
    }

    @Transactional(readOnly = true)
    public List<ChatDtos.ConversationResponse> list(UUID userId) {
        return conversations.findByParticipantUserId(userId).stream()
            .map(this::response)
            .toList();
    }

    @Transactional(readOnly = true)
    public ChatDtos.ConversationResponse get(UUID userId, UUID conversationId) {
        Conversation conversation = requireConversation(conversationId);
        requireParticipant(conversation, userId);
        return response(conversation);
    }

    /**
     * Adds a member to a group conversation. Any participant may invite, which
     * matches the open membership of community channels.
     */
    public ChatDtos.ConversationResponse addParticipant(
        UUID requesterId,
        UUID conversationId,
        UUID userId
    ) {
        Conversation conversation = requireConversation(conversationId);
        requireParticipant(conversation, requesterId);
        if (conversation.getType() != ConversationType.GROUP) {
            throw new BusinessException(ErrorCode.INVALID_CONVERSATION_TYPE,
                "participants: cannot add members to a "
                    + conversation.getType().name().toLowerCase() + " conversation"
            );
        }
        if (participants.existsByConversationIdAndUserId(conversationId, userId)) {
            throw new ConflictException(ErrorCode.PARTICIPANT_ALREADY_EXISTS,
                "This person is already in the conversation.");
        }
        conversation.addParticipant(participant(requireUser(userId)));
        return response(conversations.save(conversation));
    }

    /**
     * Removes a participant. A user may leave on their own; the creator may
     * remove anyone. The creator cannot be removed, so a conversation always
     * retains its owner.
     */
    public void removeParticipant(
        UUID requesterId,
        UUID conversationId,
        UUID userId
    ) {
        Conversation conversation = requireConversation(conversationId);
        requireParticipant(conversation, requesterId);
        if (!requesterId.equals(userId) && !requesterId.equals(conversation.getCreatedBy().getId())) {
            throw new ForbiddenException(ErrorCode.CONVERSATION_CREATOR_REQUIRED,
                "Only the conversation creator can remove other participants.");
        }
        if (userId.equals(conversation.getCreatedBy().getId())) {
            throw new ConflictException(ErrorCode.CANNOT_REMOVE_CONVERSATION_CREATOR,
                "The conversation creator can't be removed.");
        }
        ConversationParticipant target = conversation.getParticipants().stream()
            .filter(p -> p.getUser().getId().equals(userId))
            .findFirst()
            .orElseThrow(() -> new ResourceNotFoundException("Participant", userId));
        conversation.removeParticipant(target);
    }

    public void delete(UUID requesterId, UUID conversationId) {
        Conversation conversation = requireConversation(conversationId);
        if (conversation.getCreatedBy() == null
            || !requesterId.equals(conversation.getCreatedBy().getId())) {
            throw new ForbiddenException(ErrorCode.CONVERSATION_CREATOR_REQUIRED,
                "Only the conversation creator can delete it.");
        }
        conversations.delete(conversation);
    }

    private Conversation requireConversation(UUID id) {
        return conversations.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Conversation", id));
    }

    private User requireUser(UUID id) {
        return users.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private void requireParticipant(Conversation conversation, UUID userId) {
        boolean member = conversation.getParticipants().stream()
            .anyMatch(p -> p.getUser().getId().equals(userId));
        if (!member) {
            throw new ForbiddenException(ErrorCode.JOIN_CONVERSATION_REQUIRED,
                "Join the conversation before participating.");
        }
    }

    private static String title(ConversationType type, String title) {
        if (type == ConversationType.DIRECT || title == null || title.isBlank()) {
            return null;
        }
        return title.trim();
    }

    private static ConversationParticipant participant(User user) {
        ConversationParticipant participant = new ConversationParticipant();
        participant.setUser(user);
        return participant;
    }

    private ChatDtos.ConversationResponse response(Conversation conversation) {
        Set<ChatDtos.Participant> members = conversation.getParticipants().stream()
            .map(this::participantDto)
            .collect(Collectors.toCollection(LinkedHashSet::new));
        return new ChatDtos.ConversationResponse(
            conversation.getId(),
            conversation.getType(),
            conversation.getTitle(),
            conversation.getCreatedBy() == null ? null : conversation.getCreatedBy().getId(),
            members,
            conversation.getCreatedAt(),
            conversation.getUpdatedAt()
        );
    }

    private ChatDtos.Participant participantDto(ConversationParticipant participant) {
        User user = participant.getUser();
        return new ChatDtos.Participant(
            user.getId(),
            user.getDisplayName(),
            participant.getCreatedAt()
        );
    }
}
