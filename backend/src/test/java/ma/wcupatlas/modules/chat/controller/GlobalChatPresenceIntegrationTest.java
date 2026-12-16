package ma.wcupatlas.modules.chat.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Type;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.SessionTestSupport;
import ma.wcupatlas.modules.chat.presence.OnlineUserService;
import ma.wcupatlas.modules.chat.presence.PresenceEvent;
import ma.wcupatlas.modules.chat.presence.PresenceStatus;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.messaging.converter.JacksonJsonMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * End-to-end presence of the global chat over real STOMP sessions:
 * connecting broadcasts ONLINE to every other connected user, closing the
 * session broadcasts OFFLINE, and reconnecting broadcasts ONLINE again.
 *
 * <p>Clients authenticate through an HTTP session cookie and observe the updates on
 * {@link OnlineUserService#PRESENCE_TOPIC}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class GlobalChatPresenceIntegrationTest {

    private static final long TIMEOUT_SECONDS = 10;
    private static final String PASSWORD = "StrongPass123!";

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private OnlineUserService onlineUsers;

    private WebSocketStompClient client;
    private StompSession aliceSession;
    private StompSession bobSession;
    private StompSession carolSession;

    @BeforeEach
    void setUp() {
        client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new JacksonJsonMessageConverter());
    }

    @AfterEach
    void tearDown() {
        disconnect(aliceSession);
        disconnect(bobSession);
        disconnect(carolSession);
        client.stop();
    }

    @Test
    void connectingUserIsBroadcastAsOnlineToEverySubscriber() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        User carol = createUser("Carol");
        aliceSession = connect(sessionCookie(alice));
        carolSession = connect(sessionCookie(carol));

        BlockingQueue<PresenceEvent> receivedByAlice = subscribe(aliceSession);
        BlockingQueue<PresenceEvent> receivedByCarol = subscribe(carolSession);
        awaitPresenceSubscription(receivedByAlice);
        awaitPresenceSubscription(receivedByCarol);
        assertThat(isOnline(alice.getId())).isTrue();

        bobSession = connect(sessionCookie(bob));

        PresenceEvent forAlice = await(receivedByAlice, bob.getId());
        PresenceEvent forCarol = await(receivedByCarol, bob.getId());

        assertThat(forAlice.status()).isEqualTo(PresenceStatus.ONLINE);
        assertThat(forAlice.displayName()).isEqualTo("Bob");
        assertThat(forCarol).as("every subscriber receives the same update").isEqualTo(forAlice);
        assertThat(isOnline(bob.getId())).isTrue();
    }

    @Test
    void disconnectingUserIsBroadcastAsOffline() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(sessionCookie(alice));
        BlockingQueue<PresenceEvent> receivedByAlice = subscribe(aliceSession);
        bobSession = connect(sessionCookie(bob));
        await(receivedByAlice, bob.getId());

        bobSession.disconnect();
        bobSession = null;

        PresenceEvent forAlice = await(receivedByAlice, bob.getId());
        assertThat(forAlice.status()).isEqualTo(PresenceStatus.OFFLINE);
        assertThat(forAlice.displayName()).isEqualTo("Bob");
        assertThat(isOnline(bob.getId())).isFalse();
    }

    @Test
    void reconnectingUserIsBroadcastAsOnlineAgain() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(sessionCookie(alice));
        BlockingQueue<PresenceEvent> receivedByAlice = subscribe(aliceSession);
        bobSession = connect(sessionCookie(bob));
        assertThat(await(receivedByAlice, bob.getId()).status())
            .isEqualTo(PresenceStatus.ONLINE);

        bobSession.disconnect();
        bobSession = null;
        assertThat(await(receivedByAlice, bob.getId()).status())
            .isEqualTo(PresenceStatus.OFFLINE);

        bobSession = connect(sessionCookie(bob));

        PresenceEvent forAlice = await(receivedByAlice, bob.getId());
        assertThat(forAlice.status()).isEqualTo(PresenceStatus.ONLINE);
        assertThat(isOnline(bob.getId())).isTrue();
    }

    private boolean isOnline(UUID userId) {
        return onlineUsers.onlineUsers().stream()
            .anyMatch(event -> event.userId().equals(userId));
    }

    private User createUser(String displayName) {
        User user = new User();
        user.setEmail(displayName.toLowerCase() + "-" + UUID.randomUUID() + "@example.com");
        user.setDisplayName(displayName);
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        return users.saveAndFlush(user);
    }

    private String sessionCookie(User user) throws Exception {
        return SessionTestSupport.loginCookie(port, user.getEmail(), PASSWORD);
    }

    private StompSession connect(String sessionCookie) throws Exception {
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        headers.add(org.springframework.http.HttpHeaders.COOKIE, sessionCookie);
        return client.connectAsync("ws://localhost:" + port + "/ws",
                headers, new StompHeaders(),
                new StompSessionHandlerAdapter() {
                })
            .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private BlockingQueue<PresenceEvent> subscribe(StompSession session) {
        BlockingQueue<PresenceEvent> received = new LinkedBlockingQueue<>();
        session.subscribe(OnlineUserService.PRESENCE_TOPIC, new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return PresenceEvent.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add((PresenceEvent) payload);
            }
        });
        return received;
    }

    /**
     * The simple broker does not answer STOMP RECEIPT frames, so a presence
     * broadcast is the only observable proof that a subscription is
     * registered. Connect and disconnect short-lived users until the
     * subscription receives one, then start clean.
     */
    private void awaitPresenceSubscription(BlockingQueue<PresenceEvent> received) throws Exception {
        for (int attempt = 0; attempt < 20; attempt++) {
            User warmUp = createUser("Warm-up");
            StompSession warmUpSession = connect(sessionCookie(warmUp));
            PresenceEvent event = received.poll(500, TimeUnit.MILLISECONDS);
            disconnect(warmUpSession);
            if (event != null && event.status() == PresenceStatus.ONLINE) {
                received.clear();
                return;
            }
        }
        throw new IllegalStateException(
            "Client did not subscribe to " + OnlineUserService.PRESENCE_TOPIC + " in time"
        );
    }

    /** Waits for the next update about that user, ignoring the others. */
    private PresenceEvent await(BlockingQueue<PresenceEvent> received, UUID userId)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(TIMEOUT_SECONDS);
        while (System.nanoTime() < deadline) {
            PresenceEvent event = received.poll(200, TimeUnit.MILLISECONDS);
            if (event != null && userId.equals(event.userId())) {
                return event;
            }
        }
        throw new AssertionError(
            "No presence update for user " + userId + " was broadcast in time"
        );
    }

    private static void disconnect(StompSession session) {
        if (session != null && session.isConnected()) {
            session.disconnect();
        }
    }
}
