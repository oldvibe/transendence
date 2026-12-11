package ma.wcupatlas.modules.chat.controller;

import jakarta.validation.Valid;
import java.time.Instant;
import ma.wcupatlas.modules.chat.dto.TestMessageRequest;
import ma.wcupatlas.modules.chat.dto.TestMessageResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.stereotype.Controller;

/**
 * Minimal STOMP round-trip used to verify the end-to-end WebSocket wiring
 * (see {@code WebSocketConfig}): clients connect to {@code /ws}, send to
 * {@code /app/test} and every subscriber of {@code /topic/test} receives the
 * same broadcast — including the client that sent it.
 *
 * <p>HTTP controllers in this project are {@code @RestController}s; this one is
 * a {@code @Controller} because it handles STOMP messages rather than HTTP
 * requests.
 */
@Controller
public class WebSocketTestController 
{

	private static final Logger log = LoggerFactory.getLogger(WebSocketTestController.class);

	/**
	 * Receives a message on the application destination {@code /test} and
	 * broadcasts the response to the broker destination {@code /topic/test}.
	 */
	@MessageMapping("/test")
	@SendTo("/topic/test")
	public TestMessageResponse broadcast(@Valid @Payload TestMessageRequest request) {
		log.debug("WebSocket test broadcast from sender={}", request.sender());
		return new TestMessageResponse(request.sender(), request.content(), Instant.now());
	}
}
