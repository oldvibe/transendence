package ma.wcupatlas.config;

import java.util.UUID;
import ma.wcupatlas.modules.auth.security.UserPrincipal;
import ma.wcupatlas.modules.auth.service.JwtService;
import ma.wcupatlas.modules.user.repository.UserRepository;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/** STOMP transport for authenticated community chat; REST remains the history API. */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final JwtService jwtService;
    private final UserRepository users;

    public WebSocketConfig(JwtService jwtService, UserRepository users) {
        this.jwtService = jwtService;
        this.users = users;
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic", "/queue");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry
            .addEndpoint("/ws")
            .setAllowedOriginPatterns(
                "http://localhost:*",
                "http://127.0.0.1:*"
            )
            .withSockJS();
    }

    @Override
    public void configureClientInboundChannel(
        org.springframework.messaging.simp.config.ChannelRegistration registration
    ) {
        registration.interceptors(
            new ChannelInterceptor() {
                @Override
                public Message<?> preSend(
                    Message<?> message,
                    MessageChannel channel
                ) {
                    StompHeaderAccessor accessor = StompHeaderAccessor.wrap(
                        message
                    );
                    if (StompCommand.CONNECT.equals(accessor.getCommand())) {
                        String authorization = accessor.getFirstNativeHeader(
                            "Authorization"
                        );
                        if (
                            authorization == null ||
                            !authorization.startsWith("Bearer ")
                        ) throw new org.springframework.security.access.AccessDeniedException(
                            "Authentication required"
                        );
                        String token = authorization.substring(7);
                        if (
                            !jwtService.validateToken(token) ||
                            !"ACCESS".equals(jwtService.extractTokenType(token))
                        ) throw new org.springframework.security.access.AccessDeniedException(
                            "Invalid access token"
                        );
                        UUID id = jwtService.extractUserId(token);
                        UserPrincipal principal = users
                            .findById(id)
                            .map(UserPrincipal::from)
                            .orElseThrow(() ->
                                new org.springframework.security.access.AccessDeniedException(
                                    "Unknown user"
                                )
                            );
                        accessor.setUser(
                            new UsernamePasswordAuthenticationToken(
                                principal,
                                null,
                                principal.getAuthorities()
                            )
                        );
                    }
                    return message;
                }
            }
        );
    }
}
