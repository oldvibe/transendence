package ma.wcupatlas.modules.auth.security;

import java.security.Principal;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Restricts STOMP traffic to authenticated HTTP-session principals and the
 * application's supported chat destinations.
 */
@Component
public class SessionStompAuthenticationInterceptor implements ChannelInterceptor {

    private final UserRepository users;

    public SessionStompAuthenticationInterceptor(UserRepository users) {
        this.users = users;
    }

    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
        if (accessor == null) {
            return message;
        }
        StompCommand command = accessor.getCommand();
        if (StompCommand.CONNECT.equals(command)) {
            requireAuthenticated(accessor.getUser());
        } else if (StompCommand.SEND.equals(command) || StompCommand.SUBSCRIBE.equals(command)) {
            requireAuthenticated(accessor.getUser());
            requireCurrentAccount(accessor.getUser());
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

    /**
     * An open connection outlives the HTTP request that created it, so it is refused here if the
     * account was disabled or deleted, or its password changed, since then. Spring then closes
     * the connection. These are the same rules as {@link EnabledAccountSessionFilter}.
     */
    private void requireCurrentAccount(Principal principal) {
        if (!(principal instanceof Authentication authentication)
            || !(authentication.getPrincipal() instanceof UserPrincipal signedIn)
            || users.findById(signedIn.userId())
                .filter(user -> user.isEnabled() && signedIn.hasCurrentPassword(user))
                .isEmpty()) {
            throw new AccessDeniedException("Please sign in to continue.");
        }
    }

    private void requireAuthenticated(Principal principal) {
        if (!(principal instanceof Authentication authentication)
            || !authentication.isAuthenticated()
            || authentication instanceof AnonymousAuthenticationToken) {
            throw new AccessDeniedException("Please sign in to continue.");
        }
    }
}
