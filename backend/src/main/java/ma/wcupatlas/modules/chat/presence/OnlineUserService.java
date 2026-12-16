package ma.wcupatlas.modules.chat.presence;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;


@Service
public class OnlineUserService 
{

    /** Broker destination every global-chat client subscribes to. */
    public static final String PRESENCE_TOPIC = "/topic/global-presence";

    /** Session id -> the authenticated user that owns the STOMP session. */
    private final Map<String, OnlineUser> sessions = new ConcurrentHashMap<>();

    private final SimpMessagingTemplate messagingTemplate;

    public OnlineUserService(SimpMessagingTemplate messagingTemplate) 
    {
        this.messagingTemplate = messagingTemplate;
    }


    public void userConnected(String sessionId, UUID userId, String displayName) 
    {
        if (sessionId == null || userId == null) 
        {
            return;
        }

        boolean firstSession;
        synchronized (sessions) 
        {
            if (sessions.put(sessionId, new OnlineUser(userId, displayName)) != null) 
            {
                return;
            }
            firstSession = !hasOtherSession(userId, sessionId);
        }

        if (firstSession) 
        {
            broadcast(userId, displayName, PresenceStatus.ONLINE);
        }
    }


    public void userDisconnected(String sessionId) 
    {
        if (sessionId == null) 
        {
            return;
        }

        OnlineUser user;
        synchronized (sessions) 
        {
            user = sessions.remove(sessionId);
            // Spring can publish the disconnect event more than once for the
            // same session, and the user may still have another tab open.
            if (user == null || hasOtherSession(user.id(), sessionId)) 
            {
                return;
            }
        }

        broadcast(user.id(), user.displayName(), PresenceStatus.OFFLINE);
    }

    /**
     * Everyone online now, each user once. A client loads this after it
     * subscribes, because the topic only reports later changes.
     */
    public List<PresenceEvent> onlineUsers()
    {
        // By id only: a user renamed between two tabs has two names here but is one person.
        Map<UUID, PresenceEvent> online = new LinkedHashMap<>();
        sessions.values().forEach(user -> online.putIfAbsent(
            user.id(), new PresenceEvent(user.id(), user.displayName(), PresenceStatus.ONLINE)));
        return List.copyOf(online.values());
    }

    private boolean hasOtherSession(UUID userId, String sessionId) 
    {
        return sessions.entrySet().stream()
            .anyMatch(entry -> !entry.getKey().equals(sessionId)
                && entry.getValue().id().equals(userId));
    }

    private void broadcast(UUID userId, String displayName, PresenceStatus status) 
    {
        messagingTemplate.convertAndSend( PRESENCE_TOPIC, new PresenceEvent(userId, displayName, status) );
    }

    private record OnlineUser(UUID id, String displayName) 
    {
    }
}
