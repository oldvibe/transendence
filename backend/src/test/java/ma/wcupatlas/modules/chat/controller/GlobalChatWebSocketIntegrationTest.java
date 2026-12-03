package ma.wcupatlas.modules.chat.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Type;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.auth.service.JwtService;
import ma.wcupatlas.modules.chat.dto.ChatMessageRequest;
import ma.wcupatlas.modules.chat.dto.ChatMessageResponse;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import ma.wcupatlas.modules.chat.repository.ChatMessageRepository;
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

/**
 * End-to-end real-time global chat: two authenticated users connect over
 * STOMP, both subscribe to {@code /topic/global-chat}, one sends to
 * {@code /app/chat/global}, and both receive the same message — which is
 * already persisted in PostgreSQL when it is broadcast.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class GlobalChatWebSocketIntegrationTest {

    private static final long TIMEOUT_SECONDS = 10;

    @LocalServerPort
    private int port;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository users;

    @Autowired
    private ChatMessageRepository messages;

    private WebSocketStompClient client;
    private StompSession aliceSession;
    private StompSession bobSession;

    @BeforeEach
    void setUp() {
        client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new JacksonJsonMessageConverter());
    }

    @AfterEach
    void tearDown() {
        if (aliceSession != null && aliceSession.isConnected()) {
            aliceSession.disconnect();
        }
        if (bobSession != null && bobSession.isConnected()) {
            bobSession.disconnect();
        }
        client.stop();
    }

    @Test
    void authenticatedClientsReceiveTheSamePersistedGlobalMessage() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(jwtService.generateAccessToken(alice));
        bobSession = connect(jwtService.generateAccessToken(bob));

        BlockingQueue<ChatMessageResponse> receivedByAlice = subscribe(aliceSession);
        BlockingQueue<ChatMessageResponse> receivedByBob = subscribe(bobSession);
        awaitBothSubscribed(aliceSession, receivedByAlice, receivedByBob);

        aliceSession.send("/app/chat/global", new ChatMessageRequest("hello from alice"));

        ChatMessageResponse forAlice = receivedByAlice.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        ChatMessageResponse forBob = receivedByBob.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);

        assertThat(forAlice).as("sender's own subscription receives the broadcast").isNotNull();
        assertThat(forBob).as("other connected user receives the broadcast").isNotNull();
        assertThat(forBob.id()).isEqualTo(forAlice.id());
        assertThat(forAlice.content()).isEqualTo("hello from alice");
        assertThat(forAlice.senderId()).isEqualTo(alice.getId());
        assertThat(forAlice.senderName()).isEqualTo("Alice");
        assertThat(forAlice.createdAt()).isNotNull();
        assertThat(forAlice.conversationId()).isNotNull();

        ChatMessage persisted = messages.findById(forAlice.id()).orElseThrow();
        assertThat(persisted.getContent()).isEqualTo("hello from alice");
        assertThat(persisted.getSender().getId()).isEqualTo(alice.getId());
        assertThat(persisted.getConversation().getId()).isEqualTo(forAlice.conversationId());
    }

    @Test
    void connectWithoutAccessTokenIsRejected() {
        assertThatThrownBy(() -> client
            .connectAsync(url(), new StompSessionHandlerAdapter() {
            })
            .get(5, TimeUnit.SECONDS))
            .isInstanceOf(Exception.class);
    }

    private User createUser(String displayName) {
        User user = new User();
        user.setEmail(displayName.toLowerCase() + "-" + UUID.randomUUID() + "@example.com");
        user.setDisplayName(displayName);
        user.setPasswordHash("unused");
        return users.saveAndFlush(user);
    }

    private StompSession connect(String accessToken) throws Exception {
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", "Bearer " + accessToken);
        return client.connectAsync(url(), new WebSocketHttpHeaders(), connectHeaders,
                new StompSessionHandlerAdapter() {
                })
            .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private String url() {
        return "ws://localhost:" + port + "/ws";
    }

    /**
     * The simple broker does not answer STOMP RECEIPT frames, so a broadcast is
     * the only observable proof that a subscription is registered. Send
     * warm-up messages until both clients see one, then start clean.
     */
    private void awaitBothSubscribed(
        StompSession sender,
        BlockingQueue<ChatMessageResponse> receivedByAlice,
        BlockingQueue<ChatMessageResponse> receivedByBob
    ) throws Exception {
        for (int attempt = 0; attempt < 20; attempt++) {
            sender.send("/app/chat/global", new ChatMessageRequest("warm-up"));
            if (receivedByAlice.poll(500, TimeUnit.MILLISECONDS) != null
                && receivedByBob.poll(500, TimeUnit.MILLISECONDS) != null) {
                receivedByAlice.clear();
                receivedByBob.clear();
                return;
            }
        }
        throw new IllegalStateException(
            "Both clients did not subscribe to /topic/global-chat in time"
        );
    }

    private BlockingQueue<ChatMessageResponse> subscribe(StompSession session) {
        BlockingQueue<ChatMessageResponse> received = new LinkedBlockingQueue<>();
        session.subscribe("/topic/global-chat", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return ChatMessageResponse.class;
            }

            @Override
            public void handleFrame(StompHeaders headers, Object payload) {
                received.add((ChatMessageResponse) payload);
            }
        });
        return received;
    }
}
