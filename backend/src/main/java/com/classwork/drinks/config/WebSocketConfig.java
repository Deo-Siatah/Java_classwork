package com.classwork.drinks.config;

import java.util.List;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * STOMP over WebSocket with a SockJS fallback on {@code /ws-stock-alerts}. The same origin allow-list as
 * the REST API is reused so a browser on the deployed frontend can open the socket.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final CorsProperties cors;

    public WebSocketConfig(CorsProperties cors) {
        this.cors = cors;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        String[] origins = allowedOrigins();
        // The bare path serves native WebSocket clients (curl, tests, non-browser tools)...
        registry.addEndpoint("/ws-stock-alerts")
                .setAllowedOriginPatterns(origins);
        // ...and the SockJS registration below gives browsers the fallback transports.
        registry.addEndpoint("/ws-stock-alerts")
                .setAllowedOriginPatterns(origins)
                .withSockJS();
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    private String[] allowedOrigins() {
        List<String> origins = cors.allowedOrigins();
        if (origins == null || origins.isEmpty()) {
            return new String[] {"http://localhost:5173"};
        }
        return origins.toArray(String[]::new);
    }
}
