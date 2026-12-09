package ma.wcupatlas.modules.auth.security;

import java.util.UUID;
import ma.wcupatlas.modules.auth.service.JwtService;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.springframework.http.HttpHeaders;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Authenticates STOMP clients with the same access token as the HTTP API.
 * Browsers cannot attach an {@code Authorization} header to the WebSocket
 * handshake, so the token travels in the STOMP CONNECT frame
 * ({@code Authorization: Bearer <accessToken>}) and is validated here, before
 * any application message is dispatched.
 *
 * <p>A missing, expired or non-access token rejects the CONNECT frame, which
 * the STOMP protocol reports to the client as an error frame. Once the
 * session's user is set, Spring propagates it to every message on that
 * session, so {@code @MessageMapping} handlers can rely on
 * {@code Principal} being a {@link UserPrincipal}.
 */
@Component
public class JwtStompAuthenticationInterceptor implements ChannelInterceptor {

    private static final String BEARER_PREFIX = "Bearer ";
    private static final String ACCESS_TOKEN_TYPE = "ACCESS";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    public JwtStompAuthenticationInterceptor(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        // The accessor attached by the STOMP decoder must be mutated in place:
        // a wrapped copy would set the user only on the copy, not on the
        // session that later messages are dispatched for.
        StompHeaderAccessor accessor =
            MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (StompCommand.CONNECT.equals(command)) {
            accessor.setUser(authenticate(accessor.getFirstNativeHeader(HttpHeaders.AUTHORIZATION)));
        } else if (StompCommand.SEND.equals(command) || StompCommand.SUBSCRIBE.equals(command)) {
            if (!(accessor.getUser() instanceof UsernamePasswordAuthenticationToken authentication)
                || !authentication.isAuthenticated()) {
                throw new AccessDeniedException("Please sign in to continue.");
            }
            String destination = accessor.getDestination();
            boolean allowed = StompCommand.SEND.equals(command)
                ? "/app/chat/global".equals(destination) || "/app/test".equals(destination)
                : "/topic/global-chat".equals(destination) || "/topic/global-presence".equals(destination)
                    || "/topic/test".equals(destination);
            if (!allowed) {
                throw new AccessDeniedException("This destination is not available.");
            }
        }
        return message;
    }

    private UsernamePasswordAuthenticationToken authenticate(String authorization) {
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            throw new AccessDeniedException("Please sign in to continue.");
        }

        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        if (!jwtService.validateToken(token)
            || !ACCESS_TOKEN_TYPE.equals(jwtService.extractTokenType(token))) {
            throw new AccessDeniedException("Your session has expired. Please sign in again.");
        }

        UUID userId = jwtService.extractUserId(token);
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new AccessDeniedException("Please sign in to continue."));
        UserPrincipal principal = UserPrincipal.from(user);
        return new UsernamePasswordAuthenticationToken(
            principal,
            null,
            principal.getAuthorities()
        );
    }
}
