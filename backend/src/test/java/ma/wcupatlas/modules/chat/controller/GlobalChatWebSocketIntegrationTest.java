package ma.wcupatlas.modules.chat.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import javax.crypto.SecretKey;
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
import org.springframework.beans.factory.annotation.Value;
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
 *
 * <p>The remaining tests cover the security and reliability rules around that
 * workflow: token rejection, validation, sender identity, disconnect
 * isolation, reconnection and the REST history endpoint.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class GlobalChatWebSocketIntegrationTest {

    private static final long TIMEOUT_SECONDS = 10;
    private static final long ABSENT_MESSAGE_WAIT_MS = 1_000;

    @LocalServerPort
    private int port;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository users;

    @Autowired
    private ChatMessageRepository messages;

    @Value("${app.jwt.secret:change-me-256-bits}")
    private String jwtSecret;

    private final ObjectMapper objectMapper = new ObjectMapper();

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
        disconnect(aliceSession);
        disconnect(bobSession);
        client.stop();
    }

    @Test
    void clientCannotPublishDirectlyToTheBrokerTopic() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(jwtService.generateAccessToken(alice));
        bobSession = connect(jwtService.generateAccessToken(bob));
        BlockingQueue<ChatMessageResponse> receivedByAlice = subscribe(aliceSession);
        BlockingQueue<ChatMessageResponse> receivedByBob = subscribe(bobSession);
        awaitBothSubscribed(aliceSession, receivedByAlice, receivedByBob);

        aliceSession.send("/topic/global-chat", Map.of("content", "forged"));

        assertThat(receivedByBob.poll(ABSENT_MESSAGE_WAIT_MS, TimeUnit.MILLISECONDS))
            .as("clients cannot bypass the validated chat handler")
            .isNull();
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

    @Test
    void invalidExpiredAndRefreshTokensAreRejected() {
        User alice = createUser("Alice");

        assertConnectRejected("Bearer not-a-jwt");
        assertConnectRejected("Bearer " + expiredAccessToken(alice));
        assertConnectRejected("Bearer " + jwtService.generateRefreshToken(alice));
    }

    @Test
    void senderIdentityComesFromTheAuthenticatedSessionNotThePayload() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(jwtService.generateAccessToken(alice));
        bobSession = connect(jwtService.generateAccessToken(bob));

        BlockingQueue<ChatMessageResponse> receivedByAlice = subscribe(aliceSession);
        BlockingQueue<ChatMessageResponse> receivedByBob = subscribe(bobSession);
        awaitBothSubscribed(aliceSession, receivedByAlice, receivedByBob);

        aliceSession.send("/app/chat/global", Map.of(
            "content", "trying to impersonate bob",
            "senderId", bob.getId().toString(),
            "senderName", "Bob"
        ));

        ChatMessageResponse received = receivedByBob.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        assertThat(received).isNotNull();
        assertThat(received.senderId()).isEqualTo(alice.getId());
        assertThat(received.senderName()).isEqualTo("Alice");

        ChatMessage persisted = messages.findById(received.id()).orElseThrow();
        assertThat(persisted.getSender().getId()).isEqualTo(alice.getId());
    }

    @Test
    void blankAndOversizedMessagesAreRejectedWithoutBeingPersistedOrBroadcast() throws Exception {
        User alice = createUser("Alice");
        aliceSession = connect(jwtService.generateAccessToken(alice));

        BlockingQueue<ChatMessageResponse> received = subscribe(aliceSession);
        awaitSubscribed(aliceSession, received);
        long messagesBefore = messages.count();

        aliceSession.send("/app/chat/global", Map.of("content", "   "));
        aliceSession.send("/app/chat/global", Map.of("content", "x".repeat(2001)));

        assertThat(received.poll(ABSENT_MESSAGE_WAIT_MS, TimeUnit.MILLISECONDS))
            .as("invalid messages are never broadcast")
            .isNull();
        assertThat(messages.count()).isEqualTo(messagesBefore);
    }

    @Test
    void restHistoryRequiresAuthenticationAndReturnsPersistedMessages() throws Exception {
        User alice = createUser("Alice");
        aliceSession = connect(jwtService.generateAccessToken(alice));

        BlockingQueue<ChatMessageResponse> received = subscribe(aliceSession);
        awaitSubscribed(aliceSession, received);
        aliceSession.send("/app/chat/global", new ChatMessageRequest("history message"));
        ChatMessageResponse persisted = received.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        assertThat(persisted).isNotNull();

        HttpResponse<String> anonymous = historyRequest(null);
        assertThat(anonymous.statusCode()).isEqualTo(401);

        HttpResponse<String> invalid = historyRequest("not-a-jwt");
        assertThat(invalid.statusCode()).isEqualTo(401);

        HttpResponse<String> authenticated = historyRequest(jwtService.generateAccessToken(alice));
        assertThat(authenticated.statusCode()).isEqualTo(200);

        JsonNode body = objectMapper.readTree(authenticated.body());
        assertThat(body.get("content").isArray()).isTrue();
        boolean found = false;
        for (JsonNode message : body.get("content")) {
            if ("history message".equals(message.get("content").asText())) {
                found = true;
                assertThat(message.get("senderId").asText()).isEqualTo(alice.getId().toString());
                assertThat(message.get("senderName").asText()).isEqualTo("Alice");
                assertThat(message.get("createdAt").asText()).isNotBlank();
            }
        }
        assertThat(found).as("REST history contains the persisted message").isTrue();
    }

    @Test
    void oneClientDisconnectingAndReconnectingDoesNotAffectTheOther() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(jwtService.generateAccessToken(alice));
        bobSession = connect(jwtService.generateAccessToken(bob));

        BlockingQueue<ChatMessageResponse> receivedByAlice = subscribe(aliceSession);
        BlockingQueue<ChatMessageResponse> receivedByBob = subscribe(bobSession);
        awaitBothSubscribed(aliceSession, receivedByAlice, receivedByBob);

        aliceSession.send("/app/chat/global", new ChatMessageRequest("before disconnect"));
        assertThat(receivedByAlice.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS)).isNotNull();
        assertThat(receivedByBob.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS)).isNotNull();

        bobSession.disconnect();
        bobSession = null;

        aliceSession.send("/app/chat/global", new ChatMessageRequest("after disconnect"));
        assertThat(receivedByAlice.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS))
            .as("remaining client keeps receiving after the other disconnects")
            .isNotNull();

        bobSession = connect(jwtService.generateAccessToken(bob));
        BlockingQueue<ChatMessageResponse> afterReconnect = subscribe(bobSession);
        awaitBothSubscribed(aliceSession, receivedByAlice, afterReconnect);

        aliceSession.send("/app/chat/global", new ChatMessageRequest("after reconnect"));
        assertThat(afterReconnect.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS))
            .as("reconnected client receives new messages again")
            .isNotNull();
        assertThat(aliceSession.isConnected()).isTrue();
    }

    private void assertConnectRejected(String authorization) {
        StompHeaders connectHeaders = new StompHeaders();
        connectHeaders.add("Authorization", authorization);
        assertThatThrownBy(() -> client
            .connectAsync(url(), new WebSocketHttpHeaders(), connectHeaders,
                new StompSessionHandlerAdapter() {
                })
            .get(5, TimeUnit.SECONDS))
            .as("STOMP CONNECT must be rejected for: %s", authorization)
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

    private HttpResponse<String> historyRequest(String accessToken) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/api/v1/chat/global/messages"))
            .GET();
        if (accessToken != null) {
            request.header("Authorization", "Bearer " + accessToken);
        }
        return HttpClient.newHttpClient().send(
            request.build(),
            HttpResponse.BodyHandlers.ofString()
        );
    }

    /**
     * Builds an access token that expired a minute ago, signed with the same key
     * the application uses (JwtService hashes short secrets with SHA-256).
     */
    private String expiredAccessToken(User user) {
        try {
            byte[] keyBytes = jwtSecret.getBytes(StandardCharsets.UTF_8);
            if (keyBytes.length < 32) {
                keyBytes = MessageDigest.getInstance("SHA-256").digest(keyBytes);
            }
            SecretKey key = Keys.hmacShaKeyFor(keyBytes);
            Instant now = Instant.now();
            return Jwts.builder()
                .subject(user.getId().toString())
                .claim("tokenType", "ACCESS")
                .issuedAt(Date.from(now.minusSeconds(3_600)))
                .expiration(Date.from(now.minusSeconds(60)))
                .signWith(key)
                .compact();
        } catch (Exception ex) {
            throw new IllegalStateException("Could not build the expired token", ex);
        }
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

    private void awaitSubscribed(
        StompSession sender,
        BlockingQueue<ChatMessageResponse> received
    ) throws Exception {
        for (int attempt = 0; attempt < 20; attempt++) {
            sender.send("/app/chat/global", new ChatMessageRequest("warm-up"));
            if (received.poll(500, TimeUnit.MILLISECONDS) != null) {
                received.clear();
                return;
            }
        }
        throw new IllegalStateException(
            "Client did not subscribe to /topic/global-chat in time"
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

    private static void disconnect(StompSession session) {
        if (session != null && session.isConnected()) {
            session.disconnect();
        }
    }
}
