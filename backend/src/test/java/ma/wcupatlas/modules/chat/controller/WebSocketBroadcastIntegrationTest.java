package ma.wcupatlas.modules.chat.controller;

import static org.assertj.core.api.Assertions.assertThat;

import java.lang.reflect.Type;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import ma.wcupatlas.modules.PostgresProperties;
import ma.wcupatlas.modules.SessionTestSupport;
import ma.wcupatlas.modules.chat.dto.TestMessageRequest;
import ma.wcupatlas.modules.chat.dto.TestMessageResponse;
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
 * Verifies the STOMP round-trip configured by {@code WebSocketConfig}: two
 * clients subscribe to {@code /topic/test}, one sends to {@code /app/test},
 * and both receive the same broadcast (requirement: a message sent by one
 * connected client is seen by all subscribers). Connections reuse an HTTP
 * session cookie, exactly like the chat channels.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresProperties.class)
class WebSocketBroadcastIntegrationTest {

	private static final long TIMEOUT_SECONDS = 10;
	private static final String PASSWORD = "StrongPass123!";

	@LocalServerPort
	private int port;

	@Autowired
	private UserRepository users;

	@Autowired
	private PasswordEncoder passwordEncoder;

	private String sessionCookie;
	private WebSocketStompClient client;
	private StompSession clientA;
	private StompSession clientB;

	@BeforeEach
	void setUp() throws Exception {
		User user = new User();
		user.setEmail("stomp-" + UUID.randomUUID() + "@example.com");
		user.setDisplayName("Stomp tester");
		user.setPasswordHash(passwordEncoder.encode(PASSWORD));
		user = users.saveAndFlush(user);
		sessionCookie = SessionTestSupport.loginCookie(port, user.getEmail(), PASSWORD);

		client = new WebSocketStompClient(new StandardWebSocketClient());
		client.setMessageConverter(new JacksonJsonMessageConverter());
	}

	@AfterEach
	void tearDown() {
		if (clientA != null && clientA.isConnected()) {
			clientA.disconnect();
		}
		if (clientB != null && clientB.isConnected()) {
			clientB.disconnect();
		}
		client.stop();
	}

	@Test
	void broadcastReachesBothConnectedClients() throws Exception {
		clientA = connect();
		clientB = connect();

		BlockingQueue<TestMessageResponse> receivedByA = subscribe(clientA);
		BlockingQueue<TestMessageResponse> receivedByB = subscribe(clientB);

		awaitBothSubscribed(receivedByA, receivedByB);

		clientA.send("/app/test", new TestMessageRequest("alice", "hello atlas"));

		TestMessageResponse forA = receivedByA.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);
		TestMessageResponse forB = receivedByB.poll(TIMEOUT_SECONDS, TimeUnit.SECONDS);

		assertThat(forA).as("sender's own subscription receives the broadcast").isNotNull();
		assertThat(forB).as("second client receives the same broadcast").isNotNull();
		assertThat(forA.content()).isEqualTo("hello atlas");
		assertThat(forA.sender()).isEqualTo("alice");
		assertThat(forB.content()).isEqualTo(forA.content());
		assertThat(forB.sender()).isEqualTo(forA.sender());
		assertThat(forB.timestamp()).isEqualTo(forA.timestamp());
	}

	private StompSession connect() throws Exception {
		WebSocketHttpHeaders headers = new WebSocketHttpHeaders();
		headers.add(org.springframework.http.HttpHeaders.COOKIE, sessionCookie);
		return client.connectAsync("ws://localhost:" + port + "/ws",
				headers, new StompHeaders(),
				new StompSessionHandlerAdapter() {
				}).get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
	}

	/**
	 * The simple broker does not answer STOMP RECEIPT frames, so the only way to
	 * observe that a subscription is registered is to receive a broadcast. Send
	 * warm-up messages until both clients have seen one, then start clean.
	 */
	private void awaitBothSubscribed(BlockingQueue<TestMessageResponse> receivedByA,
			BlockingQueue<TestMessageResponse> receivedByB) throws Exception {
		for (int attempt = 0; attempt < 20; attempt++) {
			clientA.send("/app/test", new TestMessageRequest("warm-up", "warm-up"));
			if (receivedByA.poll(500, TimeUnit.MILLISECONDS) != null
					&& receivedByB.poll(500, TimeUnit.MILLISECONDS) != null) {
				receivedByA.clear();
				receivedByB.clear();
				return;
			}
		}
		throw new IllegalStateException("Both clients did not subscribe to /topic/test in time");
	}

	private BlockingQueue<TestMessageResponse> subscribe(StompSession session) {
		BlockingQueue<TestMessageResponse> received = new LinkedBlockingQueue<>();
		session.subscribe("/topic/test", new StompFrameHandler() {
			@Override
			public Type getPayloadType(StompHeaders headers) {
				return TestMessageResponse.class;
			}

			@Override
			public void handleFrame(StompHeaders headers, Object payload) {
				received.add((TestMessageResponse) payload);
			}
		});
		return received;
	}
}
