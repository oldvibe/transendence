package ma.wcupatlas.modules.chat.presence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.messaging.simp.SimpMessagingTemplate;

/**
 * Presence rules of the global chat: the first open session of a user makes
 * them online, the last one closing makes them offline, and every change is
 * broadcast exactly once on {@link OnlineUserService#PRESENCE_TOPIC}.
 */
class OnlineUserServiceTest {

    private final SimpMessagingTemplate messagingTemplate = mock(SimpMessagingTemplate.class);
    private final OnlineUserService service = new OnlineUserService(messagingTemplate);

    private final UUID aliceId = UUID.randomUUID();

    @Test
    void connectingBroadcastsOnline() {
        service.userConnected("alice-tab-1", aliceId, "Alice");

        assertThat(isOnline(aliceId)).isTrue();
        assertThat(broadcasts()).containsExactly(
            new PresenceEvent(aliceId, "Alice", PresenceStatus.ONLINE)
        );
    }

    @Test
    void disconnectingTheLastSessionBroadcastsOffline() {
        service.userConnected("alice-tab-1", aliceId, "Alice");

        service.userDisconnected("alice-tab-1");

        assertThat(isOnline(aliceId)).isFalse();
        assertThat(broadcasts()).containsExactly(
            new PresenceEvent(aliceId, "Alice", PresenceStatus.ONLINE),
            new PresenceEvent(aliceId, "Alice", PresenceStatus.OFFLINE)
        );
    }

    @Test
    void openingASecondSessionDoesNotBroadcastOnlineAgain() {
        service.userConnected("alice-tab-1", aliceId, "Alice");

        service.userConnected("alice-tab-2", aliceId, "Alice");

        assertThat(isOnline(aliceId)).isTrue();
        assertThat(broadcasts()).containsExactly(
            new PresenceEvent(aliceId, "Alice", PresenceStatus.ONLINE)
        );
    }

    @Test
    void onlineUsersListsEachConnectedUserOnce() {
        service.userConnected("alice-tab-1", aliceId, "Alice");
        service.userConnected("alice-tab-2", aliceId, "Alice");

        assertThat(service.onlineUsers()).containsExactly(
            new PresenceEvent(aliceId, "Alice", PresenceStatus.ONLINE)
        );
    }

    @Test
    void renamingBetweenTwoTabsStillListsTheUserOnce() {
        service.userConnected("alice-tab-1", aliceId, "Alice");
        service.userConnected("alice-tab-2", aliceId, "Alice B");

        assertThat(service.onlineUsers()).extracting(PresenceEvent::userId).containsExactly(aliceId);
    }

    @Test
    void closingOneOfTwoSessionsKeepsTheUserOnline() {
        service.userConnected("alice-tab-1", aliceId, "Alice");
        service.userConnected("alice-tab-2", aliceId, "Alice");

        service.userDisconnected("alice-tab-1");

        assertThat(isOnline(aliceId)).isTrue();
        assertThat(broadcasts())
            .as("the user is still connected from the second tab")
            .containsExactly(new PresenceEvent(aliceId, "Alice", PresenceStatus.ONLINE));

        service.userDisconnected("alice-tab-2");
        assertThat(isOnline(aliceId)).isFalse();
    }

    @Test
    void reconnectingBroadcastsOnlineAgain() {
        service.userConnected("alice-tab-1", aliceId, "Alice");
        service.userDisconnected("alice-tab-1");

        service.userConnected("alice-tab-2", aliceId, "Alice");

        assertThat(isOnline(aliceId)).isTrue();
        assertThat(broadcasts()).containsExactly(
            new PresenceEvent(aliceId, "Alice", PresenceStatus.ONLINE),
            new PresenceEvent(aliceId, "Alice", PresenceStatus.OFFLINE),
            new PresenceEvent(aliceId, "Alice", PresenceStatus.ONLINE)
        );
    }

    @Test
    void repeatedDisconnectEventsBroadcastOfflineOnce() {
        service.userConnected("alice-tab-1", aliceId, "Alice");

        service.userDisconnected("alice-tab-1");
        service.userDisconnected("alice-tab-1");

        assertThat(broadcasts()).containsExactly(
            new PresenceEvent(aliceId, "Alice", PresenceStatus.ONLINE),
            new PresenceEvent(aliceId, "Alice", PresenceStatus.OFFLINE)
        );
    }

    @Test
    void ignoringAnonymousSessionsNeverTouchesTheBroker() {
        service.userConnected(null, null, null);
        service.userDisconnected(null);

        verifyNoInteractions(messagingTemplate);
    }

    private boolean isOnline(UUID userId) {
        return service.onlineUsers().stream()
            .anyMatch(event -> event.userId().equals(userId));
    }

    /** Captures every payload broadcast so far on the presence topic. */
    private List<PresenceEvent> broadcasts() {
        ArgumentCaptor<Object> payload = ArgumentCaptor.forClass(Object.class);
        verify(messagingTemplate, atLeastOnce())
            .convertAndSend(eq(OnlineUserService.PRESENCE_TOPIC), payload.capture());
        verifyNoMoreInteractions(messagingTemplate);
        return payload.getAllValues().stream()
            .map(PresenceEvent.class::cast)
            .toList();
    }
}
