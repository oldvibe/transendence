package ma.wcupatlas.modules.chat.presence;

import java.security.Principal;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.user.entity.User;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

/**
 * Keeps {@link OnlineUserService} in sync with the STOMP session lifecycle.
 *
 * <p>A user connects over STOMP with an authenticated HTTP session, which
 * {@code SessionStompAuthenticationInterceptor} checks while handling the
 * CONNECT frame. {@link SessionConnectedEvent} is published once that frame
 * is accepted, so an anonymous client never appears online.
 * Closing the WebSocket session publishes {@link SessionDisconnectEvent},
 * which is where the user goes offline.
 */
@Component
public class PresenceEventListener 
{

    private final OnlineUserService onlineUsers;
    private final UserRepository users;

    public PresenceEventListener(OnlineUserService onlineUsers, UserRepository users) 
    {
        this.onlineUsers = onlineUsers;
        this.users = users;
    }

    @EventListener
    public void handleSessionConnected(SessionConnectedEvent event) 
    {
        UserPrincipal principal = principal(event.getUser());
        if (principal == null) 
        {
            return;
        }
        String sessionId = StompHeaderAccessor.wrap(event.getMessage()).getSessionId();
        String displayName = users.findById(principal.userId()).map(User::getDisplayName).orElse(null);
        onlineUsers.userConnected(sessionId, principal.userId(), displayName);
    }

    @EventListener
    public void handleSessionDisconnected(SessionDisconnectEvent event) 
    {
        onlineUsers.userDisconnected(event.getSessionId());
    }

    /** The authenticated user of a STOMP session, or {@code null} if anonymous. */
    private static UserPrincipal principal(Principal principal) 
    {
        if (principal instanceof Authentication authentication && authentication.getPrincipal() instanceof UserPrincipal userPrincipal) 
        {
            return userPrincipal;
        }
        return null;
    }
}
