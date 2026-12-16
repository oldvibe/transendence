package ma.wcupatlas.modules.auth.security;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.WebSocketHandlerDecorator;
import org.springframework.web.socket.handler.WebSocketHandlerDecoratorFactory;

/**
 * Remembers the open WebSockets so they can be closed as soon as the account behind them loses
 * access. {@link SessionStompAuthenticationInterceptor} only checks what a client sends, so without
 * this a connection that just listens would keep receiving the chat.
 */
@Component
public class OpenWebSockets implements WebSocketHandlerDecoratorFactory {

    private static final Logger log = LoggerFactory.getLogger(OpenWebSockets.class);

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();

    @Override
    public WebSocketHandler decorate(WebSocketHandler handler) {
        return new WebSocketHandlerDecorator(handler) {
            @Override
            public void afterConnectionEstablished(WebSocketSession session) throws Exception {
                sessions.put(session.getId(), session);
                super.afterConnectionEstablished(session);
            }

            @Override
            public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
                sessions.remove(session.getId());
                super.afterConnectionClosed(session, status);
            }
        };
    }

    /** Runs after the commit, so a client that reconnects at once is checked against the new state. */
    @TransactionalEventListener
    public void closeConnections(SignInsEndedEvent event) {
        sessions.values().stream()
            .filter(session -> belongsTo(session, event.userId()))
            .forEach(OpenWebSockets::close);
    }

    private static boolean belongsTo(WebSocketSession session, UUID userId) {
        return session.getPrincipal() instanceof Authentication authentication
            && authentication.getPrincipal() instanceof UserPrincipal signedIn
            && signedIn.userId().equals(userId);
    }

    private static void close(WebSocketSession session) {
        try {
            session.close(CloseStatus.POLICY_VIOLATION);
        } catch (IOException exception) {
            log.warn("Could not close WebSocket {}", session.getId(), exception);
        }
    }
}
