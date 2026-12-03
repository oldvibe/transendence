/*
class responsible for configuring how the WebSocket communication 
works between Angular and Spring Boot
*/

// what must we config ?? 
// 1- websocket endpoint where angular can connect
// 2- app distination where angular send messages for spring boot to process
// 3- mssg broker: where clients subscribe to receive mssgs

package ma.wcupatlas.config;

import ma.wcupatlas.modules.auth.security.JwtStompAuthenticationInterceptor;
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

    public WebSocketConfig(JwtStompAuthenticationInterceptor authenticationInterceptor) {
        this.authenticationInterceptor = authenticationInterceptor;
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

        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("http://localhost:4200");
    }

    @Override
    public void configureMessageBroker(
            MessageBrokerRegistry registry) {

        registry.setApplicationDestinationPrefixes("/app");

        registry.enableSimpleBroker("/topic", "/queue");
    }
}