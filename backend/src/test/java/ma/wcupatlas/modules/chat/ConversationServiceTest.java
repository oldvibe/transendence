package ma.wcupatlas.modules.chat;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import ma.wcupatlas.modules.chat.dto.ChatDtos;
import ma.wcupatlas.modules.chat.entity.Conversation;
import ma.wcupatlas.modules.chat.entity.ConversationParticipant;
import ma.wcupatlas.modules.chat.entity.ConversationType;
import ma.wcupatlas.modules.chat.repository.ConversationParticipantRepository;
import ma.wcupatlas.modules.chat.repository.ConversationRepository;
import ma.wcupatlas.modules.chat.service.ConversationService;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.ForbiddenException;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import ma.wcupatlas.shared.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class ConversationServiceTest {

    private final ConversationRepository conversations = mock(ConversationRepository.class);
    private final ConversationParticipantRepository participants =
        mock(ConversationParticipantRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final ConversationService service =
        new ConversationService(conversations, participants, users);

    private final UUID creatorId = UUID.randomUUID();
    private final UUID otherId = UUID.randomUUID();
    private final User creator = user(creatorId, "Alice");
    private final User other = user(otherId, "Bob");

    @Test
    void createAddsCreatorAndParticipantsAndSavesOnce() {
        when(users.findById(creatorId)).thenReturn(Optional.of(creator));
        when(users.findAllById(any())).thenReturn(List.of(other));
        when(conversations.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ChatDtos.ConversationResponse response = service.create(
            creatorId,
            new ChatDtos.CreateConversation(
                ConversationType.GROUP,
                "  Fans in Casablanca  ",
                Set.of(otherId)
            )
        );

        assertThat(response.type()).isEqualTo(ConversationType.GROUP);
        assertThat(response.title()).isEqualTo("Fans in Casablanca");
        assertThat(response.createdBy()).isEqualTo(creatorId);
        assertThat(response.participants())
            .extracting(ChatDtos.Participant::userId)
            .containsExactlyInAnyOrder(creatorId, otherId);
        assertThat(response.participants())
            .extracting(ChatDtos.Participant::displayName)
            .containsExactlyInAnyOrder("Alice", "Bob");
        verify(conversations).save(any(Conversation.class));
    }

    @Test
    void createRejectsDirectConversationWithoutExactlyOneOtherParticipant() {
        when(users.findById(creatorId)).thenReturn(Optional.of(creator));

        assertThatThrownBy(() -> service.create(
            creatorId,
            new ChatDtos.CreateConversation(ConversationType.DIRECT, null, Set.of(otherId, UUID.randomUUID()))
        )).isInstanceOf(BusinessException.class)
            .extracting("code").isEqualTo(ErrorCode.DIRECT_CONVERSATION_PARTICIPANTS_REQUIRED);

        assertThatThrownBy(() -> service.create(
            creatorId,
            new ChatDtos.CreateConversation(ConversationType.DIRECT, null, Set.of())
        )).isInstanceOf(BusinessException.class);

        verifyNoInteractions(participants);
        verify(conversations, never()).save(any());
    }

    @Test
    void createRejectsUnknownParticipantBeforeSaving() {
        when(users.findById(creatorId)).thenReturn(Optional.of(creator));
        when(users.findAllById(any())).thenReturn(List.of());

        assertThatThrownBy(() -> service.create(
            creatorId,
            new ChatDtos.CreateConversation(ConversationType.GROUP, "Group", Set.of(otherId))
        )).isInstanceOf(ResourceNotFoundException.class);

        verify(conversations, never()).save(any());
    }

    @Test
    void getIsForbiddenForNonParticipant() {
        Conversation conversation = conversation(creator, other);
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));

        UUID outsider = UUID.randomUUID();
        assertThatThrownBy(() -> service.get(outsider, conversation.getId()))
            .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void getReturnsConversationForParticipant() {
        Conversation conversation = conversation(creator, other);
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));

        ChatDtos.ConversationResponse response = service.get(otherId, conversation.getId());

        assertThat(response.title()).isEqualTo("Thread");
        assertThat(response.participants())
            .extracting(ChatDtos.Participant::userId)
            .containsExactlyInAnyOrder(creatorId, otherId);
    }

    @Test
    void addParticipantRequiresRequesterMembership() {
        Conversation conversation = conversation(creator, other);
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));

        assertThatThrownBy(() -> service.addParticipant(
            UUID.randomUUID(),
            conversation.getId(),
            UUID.randomUUID()
        )).isInstanceOf(ForbiddenException.class);

        verify(conversations, never()).save(any());
    }

    @Test
    void addParticipantRejectsDirectConversations() {
        Conversation conversation = conversation(creator, other);
        conversation.setType(ConversationType.DIRECT);
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));

        assertThatThrownBy(() -> service.addParticipant(
            creatorId,
            conversation.getId(),
            UUID.randomUUID()
        )).isInstanceOf(BusinessException.class);

        verify(conversations, never()).save(any());
    }

    @Test
    void addParticipantRejectsAnExistingMember() {
        Conversation conversation = conversation(creator, other);
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));
        when(participants.existsByConversationIdAndUserId(conversation.getId(), otherId))
            .thenReturn(true);

        assertThatThrownBy(() -> service.addParticipant(creatorId, conversation.getId(), otherId))
            .isInstanceOf(ConflictException.class)
            .extracting("code").isEqualTo(ErrorCode.PARTICIPANT_ALREADY_EXISTS);

        verify(conversations, never()).save(any());
    }

    @Test
    void addParticipantAddsNewMember() {
        Conversation conversation = conversation(creator, other);
        UUID thirdId = UUID.randomUUID();
        User third = user(thirdId, "Carol");
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));
        when(participants.existsByConversationIdAndUserId(conversation.getId(), thirdId))
            .thenReturn(false);
        when(users.findById(thirdId)).thenReturn(Optional.of(third));
        when(conversations.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

        ChatDtos.ConversationResponse response =
            service.addParticipant(creatorId, conversation.getId(), thirdId);

        assertThat(response.participants())
            .extracting(ChatDtos.Participant::userId)
            .containsExactlyInAnyOrder(creatorId, otherId, thirdId);
    }

    @Test
    void onlyCreatorCanRemoveAnotherParticipant() {
        Conversation conversation = conversation(creator, other);
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));

        assertThatThrownBy(() -> service.removeParticipant(
            otherId,
            conversation.getId(),
            creatorId
        )).isInstanceOf(ForbiddenException.class);

        assertThat(conversation.getParticipants()).hasSize(2);
    }

    @Test
    void creatorCannotBeRemoved() {
        Conversation conversation = conversation(creator, other);
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));

        assertThatThrownBy(() -> service.removeParticipant(
            creatorId,
            conversation.getId(),
            creatorId
        )).isInstanceOf(ConflictException.class);

        assertThat(conversation.getParticipants()).hasSize(2);
    }

    @Test
    void participantCanLeaveOnTheirOwn() {
        Conversation conversation = conversation(creator, other);
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));

        service.removeParticipant(otherId, conversation.getId(), otherId);

        assertThat(conversation.getParticipants())
            .extracting(p -> p.getUser().getId())
            .containsExactly(creatorId);
    }

    @Test
    void onlyCreatorCanDeleteConversation() {
        Conversation conversation = conversation(creator, other);
        when(conversations.findById(conversation.getId())).thenReturn(Optional.of(conversation));

        assertThatThrownBy(() -> service.delete(otherId, conversation.getId()))
            .isInstanceOf(ForbiddenException.class);
        verify(conversations, never()).delete(any());

        service.delete(creatorId, conversation.getId());
        verify(conversations).delete(conversation);
    }

    @Test
    void listMapsOnlyTheRepositoriesConversations() {
        Conversation conversation = conversation(creator, other);
        when(conversations.findByParticipantUserId(creatorId)).thenReturn(List.of(conversation));

        List<ChatDtos.ConversationResponse> result = service.list(creatorId);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).createdBy()).isEqualTo(creatorId);
        assertThat(result.get(0).participants()).hasSize(2);
    }

    private static Conversation conversation(User creator, User... members) {
        Conversation conversation = new Conversation();
        ReflectionTestUtils.setField(conversation, "id", UUID.randomUUID());
        conversation.setType(ConversationType.GROUP);
        conversation.setTitle("Thread");
        conversation.setCreatedBy(creator);
        ConversationParticipant owner = new ConversationParticipant();
        owner.setUser(creator);
        conversation.addParticipant(owner);
        for (User member : members) {
            ConversationParticipant participant = new ConversationParticipant();
            participant.setUser(member);
            conversation.addParticipant(participant);
        }
        return conversation;
    }

    private static User user(UUID id, String displayName) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getDisplayName()).thenReturn(displayName);
        return user;
    }
}
