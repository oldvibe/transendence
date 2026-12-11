package ma.wcupatlas.modules.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.chat.dto.ChatMessageRequest;
import ma.wcupatlas.modules.chat.dto.ChatMessageResponse;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import ma.wcupatlas.modules.chat.entity.Conversation;
import ma.wcupatlas.modules.chat.entity.ConversationType;
import ma.wcupatlas.modules.chat.repository.ChatMessageRepository;
import ma.wcupatlas.modules.chat.repository.ConversationParticipantRepository;
import ma.wcupatlas.modules.chat.repository.ConversationRepository;
import ma.wcupatlas.modules.chat.service.MessageService;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.dto.PageResponse;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ForbiddenException;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

class MessageServiceTest {

    private final ChatMessageRepository messages = mock(ChatMessageRepository.class);
    private final ConversationRepository conversations = mock(ConversationRepository.class);
    private final ConversationParticipantRepository participants =
        mock(ConversationParticipantRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final MessageService service =
        new MessageService(messages, conversations, participants, users);

    private final UUID senderId = UUID.randomUUID();
    private final User sender = user(senderId, "Alice");
    private final Conversation conversation = conversation();

    @Test
    void sendPersistsATrimmedMessageInTheConversation() {
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));
        when(participants.existsByConversationIdAndUserId(conversation.getId(), senderId))
            .thenReturn(true);
        when(users.findById(senderId)).thenReturn(Optional.of(sender));
        when(messages.save(any())).thenAnswer(invocation -> persisted(invocation.getArgument(0)));

        ChatMessageResponse response = service.send(
            senderId,
            conversation.getId(),
            new ChatMessageRequest("  hello atlas  ")
        );

        assertThat(response.conversationId()).isEqualTo(conversation.getId());
        assertThat(response.senderId()).isEqualTo(senderId);
        assertThat(response.senderName()).isEqualTo("Alice");
        assertThat(response.content()).isEqualTo("hello atlas");
        assertThat(response.createdAt()).isNotNull();

        ArgumentCaptor<ChatMessage> saved = ArgumentCaptor.forClass(ChatMessage.class);
        verify(messages).save(saved.capture());
        assertThat(saved.getValue().getConversation()).isEqualTo(conversation);
        assertThat(saved.getValue().getSender()).isEqualTo(sender);
        assertThat(saved.getValue().getContent()).isEqualTo("hello atlas");
    }

    @Test
    void sendIsForbiddenWhenSenderIsNotAParticipant() {
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));
        when(participants.existsByConversationIdAndUserId(conversation.getId(), senderId))
            .thenReturn(false);

        assertThatThrownBy(() -> service.send(
            senderId,
            conversation.getId(),
            new ChatMessageRequest("hello")
        )).isInstanceOf(ForbiddenException.class);

        verify(messages, never()).save(any());
        verifyNoInteractions(users);
    }

    @Test
    void sendRejectsUnknownConversation() {
        UUID unknown = UUID.randomUUID();
        when(conversations.findById(unknown)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.send(
            senderId,
            unknown,
            new ChatMessageRequest("hello")
        )).isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(participants, users, messages);
    }

    @Test
    void sendRejectsBlankContentBeforeResolvingTheSender() {
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));
        when(participants.existsByConversationIdAndUserId(conversation.getId(), senderId))
            .thenReturn(true);

        assertThatThrownBy(() -> service.send(
            senderId,
            conversation.getId(),
            new ChatMessageRequest("   ")
        )).isInstanceOf(BusinessException.class);

        verify(messages, never()).save(any());
        verifyNoInteractions(users);
    }

    @Test
    void sendRejectsContentLongerThanTheMaximum() {
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));
        when(participants.existsByConversationIdAndUserId(conversation.getId(), senderId))
            .thenReturn(true);

        assertThatThrownBy(() -> service.send(
            senderId,
            conversation.getId(),
            new ChatMessageRequest("x".repeat(2001))
        )).isInstanceOf(BusinessException.class);

        verify(messages, never()).save(any());
    }

    @Test
    void sendRejectsUnknownSender() {
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));
        when(participants.existsByConversationIdAndUserId(conversation.getId(), senderId))
            .thenReturn(true);
        when(users.findById(senderId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.send(
            senderId,
            conversation.getId(),
            new ChatMessageRequest("hello")
        )).isInstanceOf(ResourceNotFoundException.class);

        verify(messages, never()).save(any());
    }

    @Test
    void listReturnsMessagesChronologicallyByDefault() {
        ChatMessage message = message("hello");
        when(conversations.existsById(conversation.getId())).thenReturn(true);
        when(participants.existsByConversationIdAndUserId(conversation.getId(), senderId))
            .thenReturn(true);
        when(messages.findByConversationIdAndDeletedAtIsNull(eq(conversation.getId()), any(Pageable.class)))
            .thenReturn(new PageImpl<>(List.of(message)));

        PageResponse<ChatMessageResponse> page = service.list(
            senderId,
            conversation.getId(),
            PageRequest.of(0, 20)
        );

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).content()).isEqualTo("hello");
        assertThat(page.content().get(0).conversationId()).isEqualTo(conversation.getId());
        assertThat(page.totalElements()).isEqualTo(1);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(messages).findByConversationIdAndDeletedAtIsNull(eq(conversation.getId()), pageable.capture());
        assertThat(pageable.getValue().getSort())
            .isEqualTo(Sort.by(Sort.Direction.ASC, "createdAt"));
    }

    @Test
    void listIsForbiddenForNonParticipant() {
        when(conversations.existsById(conversation.getId())).thenReturn(true);
        when(participants.existsByConversationIdAndUserId(conversation.getId(), senderId))
            .thenReturn(false);

        assertThatThrownBy(() -> service.list(
            senderId,
            conversation.getId(),
            PageRequest.of(0, 20)
        )).isInstanceOf(ForbiddenException.class);

        verify(messages, never()).findByConversationIdAndDeletedAtIsNull(any(), any());
    }

    @Test
    void listRejectsUnknownConversation() {
        UUID unknown = UUID.randomUUID();
        when(conversations.existsById(unknown)).thenReturn(false);

        assertThatThrownBy(() -> service.list(
            senderId,
            unknown,
            PageRequest.of(0, 20)
        )).isInstanceOf(ResourceNotFoundException.class);

        verifyNoInteractions(participants, messages);
    }

    private ChatMessage message(String content) {
        ChatMessage message = new ChatMessage();
        ReflectionTestUtils.setField(message, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(message, "createdAt", OffsetDateTime.now());
        message.setConversation(conversation);
        message.setSender(sender);
        message.setContent(content);
        return message;
    }

    private static ChatMessage persisted(ChatMessage message) {
        ReflectionTestUtils.setField(message, "id", UUID.randomUUID());
        ReflectionTestUtils.setField(message, "createdAt", OffsetDateTime.now());
        return message;
    }

    private static Conversation conversation() {
        Conversation conversation = new Conversation();
        ReflectionTestUtils.setField(conversation, "id", UUID.randomUUID());
        conversation.setType(ConversationType.GROUP);
        conversation.setTitle("Thread");
        return conversation;
    }

    private static User user(UUID id, String displayName) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getDisplayName()).thenReturn(displayName);
        return user;
    }
}
