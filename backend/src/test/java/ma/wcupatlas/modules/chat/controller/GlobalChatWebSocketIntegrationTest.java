package ma.wcupatlas.modules.chat.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.SessionTestSupport;
import ma.wcupatlas.modules.admin.service.AdminService;
import ma.wcupatlas.modules.chat.dto.ChatMessageRequest;
import ma.wcupatlas.modules.chat.dto.ChatMessageResponse;
import ma.wcupatlas.modules.chat.entity.ChatMessage;
import ma.wcupatlas.modules.chat.repository.ChatMessageRepository;
import ma.wcupatlas.modules.user.dto.ChangePasswordRequest;
import ma.wcupatlas.modules.user.dto.DeleteUser;
import ma.wcupatlas.modules.user.entity.Role;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.RoleRepository;
import ma.wcupatlas.modules.user.repository.UserRepository;
import ma.wcupatlas.modules.user.service.UserService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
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
 * End-to-end real-time global chat: two authenticated users connect over
 * STOMP, both subscribe to {@code /topic/global-chat}, one sends to
 * {@code /app/chat/global}, and both receive the same message — which is
 * already persisted in PostgreSQL when it is broadcast.
 *
 * <p>The remaining tests cover the security and reliability rules around that
 * workflow: session rejection, validation, sender identity, disconnect
 * isolation, reconnection and the REST history endpoint.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class GlobalChatWebSocketIntegrationTest {

    private static final long TIMEOUT_SECONDS = 10;
    private static final long ABSENT_MESSAGE_WAIT_MS = 1_000;
    private static final String PASSWORD = "StrongPass123!";

    @LocalServerPort
    private int port;

    @Autowired
    private UserRepository users;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private ChatMessageRepository messages;

    @Autowired
    private AdminService adminService;

    @Autowired
    private UserService userService;

    @Autowired
    private RoleRepository roles;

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
        aliceSession = connect(sessionCookie(alice));
        bobSession = connect(sessionCookie(bob));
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
        aliceSession = connect(sessionCookie(alice));
        bobSession = connect(sessionCookie(bob));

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
    void connectWithoutSessionIsRejected() {
        assertThatThrownBy(() -> client
            .connectAsync(url(), new StompSessionHandlerAdapter() {
            })
            .get(5, TimeUnit.SECONDS))
            .isInstanceOf(Exception.class);
    }

    @Test
    void anonymousAndInvalidSessionsAreRejected() {
        assertConnectRejected(null);
        assertConnectRejected("JSESSIONID=invalid-session");
    }

    @Test
    void senderIdentityComesFromTheAuthenticatedSessionNotThePayload() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(sessionCookie(alice));
        bobSession = connect(sessionCookie(bob));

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
        aliceSession = connect(sessionCookie(alice));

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
        aliceSession = connect(sessionCookie(alice));

        BlockingQueue<ChatMessageResponse> received = subscribe(aliceSession);
        awaitSubscribed(aliceSession, received);
        aliceSession.send("/app/chat/global", new ChatMessageRequest("history message"));
        ChatMessageResponse persisted = received.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        assertThat(persisted).isNotNull();

        HttpResponse<String> anonymous = historyRequest(null);
        assertThat(anonymous.statusCode()).isEqualTo(401);

        HttpResponse<String> invalid = historyRequest("JSESSIONID=invalid-session");
        assertThat(invalid.statusCode()).isEqualTo(401);

        HttpResponse<String> authenticated = historyRequest(sessionCookie(alice));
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
    void onlinePresenceRequiresAuthentication() throws Exception {
        User alice = createUser("Alice");

        HttpResponse<String> anonymous = onlineRequest(null);
        assertThat(anonymous.statusCode()).isEqualTo(401);

        HttpResponse<String> invalid = onlineRequest("JSESSIONID=invalid-session");
        assertThat(invalid.statusCode()).isEqualTo(401);

        HttpResponse<String> authenticated = onlineRequest(sessionCookie(alice));
        assertThat(authenticated.statusCode()).isEqualTo(200);
        assertThat(objectMapper.readTree(authenticated.body()).isArray()).isTrue();
    }

    @Test
    void oneClientDisconnectingAndReconnectingDoesNotAffectTheOther() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(sessionCookie(alice));
        bobSession = connect(sessionCookie(bob));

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

        bobSession = connect(sessionCookie(bob));
        BlockingQueue<ChatMessageResponse> afterReconnect = subscribe(bobSession);
        awaitBothSubscribed(aliceSession, receivedByAlice, afterReconnect);

        aliceSession.send("/app/chat/global", new ChatMessageRequest("after reconnect"));
        assertThat(afterReconnect.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS))
            .as("reconnected client receives new messages again")
            .isNotNull();
        assertThat(aliceSession.isConnected()).isTrue();
    }

    /** The HTTP filter only sees new requests, so an open socket must be checked on its own. */
    @Test
    void disabledAccountCannotKeepChattingOverAnOpenConnection() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(sessionCookie(alice));
        bobSession = connect(sessionCookie(bob));
        BlockingQueue<ChatMessageResponse> receivedByAlice = subscribe(aliceSession);
        BlockingQueue<ChatMessageResponse> receivedByBob = subscribe(bobSession);
        awaitBothSubscribed(aliceSession, receivedByAlice, receivedByBob);

        alice.setEnabled(false);
        users.saveAndFlush(alice);
        aliceSession.send("/app/chat/global", new ChatMessageRequest("sent after disable"));

        assertThat(receivedByBob.poll(ABSENT_MESSAGE_WAIT_MS, TimeUnit.MILLISECONDS))
            .as("a disabled account cannot post")
            .isNull();
        assertThat(aliceSession.isConnected()).as("the disabled account is disconnected").isFalse();
    }

    @Test
    void connectionOpenedBeforeAPasswordChangeCannotSend() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(sessionCookie(alice));
        bobSession = connect(sessionCookie(bob));
        BlockingQueue<ChatMessageResponse> receivedByAlice = subscribe(aliceSession);
        BlockingQueue<ChatMessageResponse> receivedByBob = subscribe(bobSession);
        awaitBothSubscribed(aliceSession, receivedByAlice, receivedByBob);

        alice.setPasswordHash(passwordEncoder.encode("AnotherPass123!"));
        users.saveAndFlush(alice);
        aliceSession.send("/app/chat/global", new ChatMessageRequest("sent with the old sign-in"));

        assertThat(receivedByBob.poll(ABSENT_MESSAGE_WAIT_MS, TimeUnit.MILLISECONDS)).isNull();
        assertThat(aliceSession.isConnected()).isFalse();
    }

    /** Reading the chat needs a valid sign-in too, so the socket closes without waiting for a message. */
    @Test
    void openConnectionsCloseWhenTheAccountIsDisabled() throws Exception {
        User alice = createUser("Alice");
        User bob = createUser("Bob");
        aliceSession = connect(sessionCookie(alice));
        bobSession = connect(sessionCookie(bob));

        roles.findByName("ADMIN").orElseGet(() -> roles.saveAndFlush(new Role("ADMIN")));
        adminService.setEnabled(UUID.randomUUID(), alice.getId(), false);

        awaitDisconnected(aliceSession);
        assertThat(bobSession.isConnected()).as("other accounts stay connected").isTrue();
    }

    @Test
    void openConnectionsCloseWhenThePasswordChanges() throws Exception {
        User alice = createUser("Alice");
        aliceSession = connect(sessionCookie(alice));

        userService.changePassword(alice.getId(), new ChangePasswordRequest(PASSWORD, "AnotherPass123!"));

        awaitDisconnected(aliceSession);
    }

    @Test
    void openConnectionsCloseWhenTheAccountIsDeleted() throws Exception {
        User alice = createUser("Alice");
        aliceSession = connect(sessionCookie(alice));

        userService.deleteCurrentUser(alice.getId(), new DeleteUser(PASSWORD));

        awaitDisconnected(aliceSession);
    }

    /** Another tab of the same browser must not stay in the chat; another device must. */
    @Test
    void loggingOutClosesOnlyTheConnectionsOfThatSession() throws Exception {
        User alice = createUser("Alice");
        String laptop = sessionCookie(alice);
        aliceSession = connect(laptop);
        bobSession = connect(sessionCookie(alice));

        logout(laptop);

        awaitDisconnected(aliceSession);
        assertThat(bobSession.isConnected()).as("the other device stays connected").isTrue();
    }

    private void logout(String sessionCookie) throws Exception {
        HttpResponse<String> csrf = getRequest("/api/v1/auth/csrf", sessionCookie);
        String token = objectMapper.readTree(csrf.body()).get("token").asText();
        HttpResponse<String> response = HttpClient.newHttpClient().send(
            HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1/auth/logout"))
                .header(HttpHeaders.COOKIE, sessionCookie + "; XSRF-TOKEN=" + token)
                .header("X-XSRF-TOKEN", token)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build(),
            HttpResponse.BodyHandlers.ofString());
        assertThat(response.statusCode()).isEqualTo(204);
    }

    private static void awaitDisconnected(StompSession session) throws Exception {
        for (int attempt = 0; attempt < 50 && session.isConnected(); attempt++) {
            Thread.sleep(100);
        }
        assertThat(session.isConnected()).as("the connection is closed by the server").isFalse();
    }

    private void assertConnectRejected(String cookie) {
        WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
        if (cookie != null) {
            headers.add(HttpHeaders.COOKIE, cookie);
        }
        assertThatThrownBy(() -> client
            .connectAsync(url(), headers, new StompHeaders(),
                new StompSessionHandlerAdapter() {
                })
            .get(5, TimeUnit.SECONDS))
            .as("STOMP CONNECT must be rejected for cookie: %s", cookie)
            .isInstanceOf(Exception.class);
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
        headers.add(HttpHeaders.COOKIE, sessionCookie);
        return client.connectAsync(url(), headers, new StompHeaders(),
                new StompSessionHandlerAdapter() {
                })
            .get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private String url() {
        return "ws://localhost:" + port + "/ws";
    }

    private HttpResponse<String> historyRequest(String sessionCookie) throws Exception {
        return getRequest("/api/v1/chat/global/messages", sessionCookie);
    }

    private HttpResponse<String> onlineRequest(String sessionCookie) throws Exception {
        return getRequest("/api/v1/chat/global/online", sessionCookie);
    }

    private HttpResponse<String> getRequest(String path, String sessionCookie) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + path))
            .GET();
        if (sessionCookie != null) {
            request.header(HttpHeaders.COOKIE, sessionCookie);
        }
        return HttpClient.newHttpClient().send(
            request.build(),
            HttpResponse.BodyHandlers.ofString()
        );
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
