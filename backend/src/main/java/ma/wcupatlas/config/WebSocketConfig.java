/*
class responsible for configuring how the WebSocket communication 
works between Angular and Spring Boot
*/

// what must we config ?? 
// 1- websocket endpoint where angular can connect
// 2- app distination where angular send messages for spring boot to process
// 3- mssg broker: where clients subscribe to receive mssgs

package ma.wcupatlas.config;

import java.util.Arrays;
import ma.wcupatlas.modules.auth.security.JwtStompAuthenticationInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig
        implements WebSocketMessageBrokerConfigurer {

    private final JwtStompAuthenticationInterceptor authenticationInterceptor;
    private final String[] allowedOrigins;

    public WebSocketConfig(
            JwtStompAuthenticationInterceptor authenticationInterceptor,
            @Value("${app.cors.origin:http://localhost:4200}") String allowedOrigins) {
        this.authenticationInterceptor = authenticationInterceptor;
        this.allowedOrigins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(origin -> !origin.isEmpty())
                .toArray(String[]::new);
    }

    /**
     * Requires a valid access token in the STOMP CONNECT frame. The HTTP
     * handshake stays public because browsers cannot send an Authorization
     * header on it; authentication happens on the first STOMP frame instead.
     */
    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(authenticationInterceptor);
    }

    @Override
    public void registerStompEndpoints(
            StompEndpointRegistry registry) {

        // Same allow-list as the REST API (APP_CORS_ORIGIN), so a deployment
        // configures browser origins in exactly one place.
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns(allowedOrigins);
    }

    @Override
    public void configureMessageBroker(
            MessageBrokerRegistry registry) {

        registry.setApplicationDestinationPrefixes("/app");

        registry.enableSimpleBroker("/topic", "/queue");
    }
}