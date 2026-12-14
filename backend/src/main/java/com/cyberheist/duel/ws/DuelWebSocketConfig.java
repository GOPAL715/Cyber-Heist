package com.cyberheist.duel.ws;

import com.cyberheist.config.CorsProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

/**
 * Registers the duel socket at {@code /api/v1/ws/duels} (the same versioned
 * prefix as the REST API), behind the handshake interceptor and restricted
 * to the configured browser origins like every other cross-origin call.
 */
@Configuration
@EnableWebSocket
public class DuelWebSocketConfig implements WebSocketConfigurer {

    private final DuelWebSocketHandler handler;
    private final DuelHandshakeInterceptor interceptor;
    private final CorsProperties corsProperties;

    public DuelWebSocketConfig(DuelWebSocketHandler handler,
                               DuelHandshakeInterceptor interceptor,
                               CorsProperties corsProperties) {
        this.handler = handler;
        this.interceptor = interceptor;
        this.corsProperties = corsProperties;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        registry.addHandler(handler, "/api/v1/ws/duels")
                .setHandshakeHandler(new TokenSubProtocolHandshakeHandler())
                .addInterceptors(interceptor)
                .setAllowedOrigins(corsProperties.allowedOrigins().toArray(String[]::new));
    }
}
