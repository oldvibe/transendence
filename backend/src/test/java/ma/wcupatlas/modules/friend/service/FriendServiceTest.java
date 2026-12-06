package ma.wcupatlas.modules.friend.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import ma.wcupatlas.modules.friend.entity.Friend;
import ma.wcupatlas.modules.friend.entity.FriendStatus;
import ma.wcupatlas.modules.friend.repository.FriendRepository;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.shared.exception.BusinessException;
import ma.wcupatlas.shared.exception.ConflictException;
import ma.wcupatlas.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class FriendServiceTest {

    private static final UUID ALICE_ID = UUID.randomUUID();
    private static final UUID BOB_ID = UUID.randomUUID();

    @Mock
    private FriendRepository friends;

    @Mock
    private UserRepository users;

    private FriendService friendService;
    private User alice;
    private User bob;

    @BeforeEach
    void setUp() {
        friendService = new FriendService(friends, users);
        alice = user(ALICE_ID, "alice@example.com", "Alice");
        bob = user(BOB_ID, "bob@example.com", "Bob");
    }

    @Test
    void addFriendSavesAcceptedFriendship() {
        when(friends.existsByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(ALICE_ID, BOB_ID, BOB_ID, ALICE_ID))
            .thenReturn(false);
        when(users.findById(ALICE_ID)).thenReturn(Optional.of(alice));
        when(users.findById(BOB_ID)).thenReturn(Optional.of(bob));
        when(friends.save(any(Friend.class))).thenAnswer(call -> call.getArgument(0));

        Friend result = friendService.addFriend(ALICE_ID, BOB_ID);

        ArgumentCaptor<Friend> saved = ArgumentCaptor.forClass(Friend.class);
        verify(friends).save(saved.capture());
        assertThat(saved.getValue().getRequester()).isEqualTo(alice);
        assertThat(saved.getValue().getAddressee()).isEqualTo(bob);
        assertThat(saved.getValue().getStatus()).isEqualTo(FriendStatus.ACCEPTED);
        assertThat(result).isSameAs(saved.getValue());
    }

    @Test
    void addFriendRejectsAddingYourself() {
        assertThatThrownBy(() -> friendService.addFriend(ALICE_ID, ALICE_ID))
            .isInstanceOf(BusinessException.class)
            .hasMessageContaining("friendId");

        verifyNoInteractions(friends);
        verifyNoInteractions(users);
    }

    @Test
    void addFriendRejectsDuplicateFriendship() {
        when(friends.existsByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(ALICE_ID, BOB_ID, BOB_ID, ALICE_ID))
            .thenReturn(true);

        assertThatThrownBy(() -> friendService.addFriend(ALICE_ID, BOB_ID))
            .isInstanceOf(ConflictException.class);

        verify(friends, never()).save(any(Friend.class));
    }

    @Test
    void addFriendRejectsDuplicateFriendshipInReverseDirection() {
        when(friends.existsByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(BOB_ID, ALICE_ID, ALICE_ID, BOB_ID))
            .thenReturn(true);

        assertThatThrownBy(() -> friendService.addFriend(BOB_ID, ALICE_ID))
            .isInstanceOf(ConflictException.class);

        verify(friends, never()).save(any(Friend.class));
    }

    @Test
    void addFriendReturnsNotFoundForUnknownUser() {
        when(friends.existsByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(ALICE_ID, BOB_ID, BOB_ID, ALICE_ID))
            .thenReturn(false);
        when(users.findById(ALICE_ID)).thenReturn(Optional.of(alice));
        when(users.findById(BOB_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> friendService.addFriend(ALICE_ID, BOB_ID))
            .isInstanceOf(ResourceNotFoundException.class);

        verify(friends, never()).save(any(Friend.class));
    }

    @Test
    void removeFriendDeletesExistingFriendship() {
        Friend friendship = friendship(alice, bob, FriendStatus.ACCEPTED);
        when(friends.findByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(ALICE_ID, BOB_ID, BOB_ID, ALICE_ID))
            .thenReturn(Optional.of(friendship));

        friendService.removeFriend(ALICE_ID, BOB_ID);

        verify(friends).delete(friendship);
    }

    @Test
    void removeFriendReturnsNotFoundWhenUsersAreNotFriends() {
        when(friends.findByRequesterIdAndAddresseeIdOrRequesterIdAndAddresseeId(ALICE_ID, BOB_ID, BOB_ID, ALICE_ID))
            .thenReturn(Optional.empty());

        assertThatThrownBy(() -> friendService.removeFriend(ALICE_ID, BOB_ID))
            .isInstanceOf(ResourceNotFoundException.class);

        verify(friends, never()).delete(any(Friend.class));
    }

    @Test
    void getFriendsReturnsAcceptedFriendships() {
        Friend friendship = friendship(alice, bob, FriendStatus.ACCEPTED);
        when(friends.findByStatusAndRequesterIdOrStatusAndAddresseeIdOrderByCreatedAtDesc(
            FriendStatus.ACCEPTED, ALICE_ID, FriendStatus.ACCEPTED, ALICE_ID))
            .thenReturn(List.of(friendship));

        List<Friend> result = friendService.getFriends(ALICE_ID);

        assertThat(result).containsExactly(friendship);
        verify(friends).findByStatusAndRequesterIdOrStatusAndAddresseeIdOrderByCreatedAtDesc(
            FriendStatus.ACCEPTED, ALICE_ID, FriendStatus.ACCEPTED, ALICE_ID);
    }

    @Test
    void getFriendsReturnsEmptyListWhenUserHasNoFriends() {
        when(friends.findByStatusAndRequesterIdOrStatusAndAddresseeIdOrderByCreatedAtDesc(
            FriendStatus.ACCEPTED, ALICE_ID, FriendStatus.ACCEPTED, ALICE_ID))
            .thenReturn(List.of());

        assertThat(friendService.getFriends(ALICE_ID)).isEmpty();
    }

    private static User user(UUID id, String email, String displayName) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setEmail(email);
        user.setDisplayName(displayName);
        return user;
    }

    private static Friend friendship(User requester, User addressee, FriendStatus status) {
        Friend friend = new Friend();
        friend.setRequester(requester);
        friend.setAddressee(addressee);
        friend.setStatus(status);
        return friend;
    }
}
