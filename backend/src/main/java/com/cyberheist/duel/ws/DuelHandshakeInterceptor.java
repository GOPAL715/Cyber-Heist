package com.cyberheist.duel.ws;

import com.cyberheist.security.AuthenticatedPrincipal;
import com.cyberheist.security.JwtTokenProvider;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.HandshakeInterceptor;

/**
 * Authenticates the WebSocket handshake with the same access tokens as REST.
 *
 * <p>Browsers cannot set {@code Authorization} on a WebSocket, so the token
 * may arrive three ways, checked in order: the {@code Authorization: Bearer}
 * header (non-browser clients and tests), the
 * {@code Sec-WebSocket-Protocol} header (the browser path — the client puts
 * the token there as the subprotocol, which travels in a header rather than
 * the URL and its logs), or an {@code access_token} query parameter as a
 * last resort for debugging tools. An invalid or missing token simply
 * refuses the handshake; the security filter chain permits the path so this
 * interceptor is the gate.
 */
@Component
public class DuelHandshakeInterceptor implements HandshakeInterceptor {

    public static final String USER_ID_ATTRIBUTE = "userId";

    private final JwtTokenProvider jwtTokenProvider;

    public DuelHandshakeInterceptor(JwtTokenProvider jwtTokenProvider) {
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    public boolean beforeHandshake(ServerHttpRequest request, ServerHttpResponse response,
                                   WebSocketHandler wsHandler, Map<String, Object> attributes) {
        String token = extractToken(request);
        AuthenticatedPrincipal principal = token == null ? null : jwtTokenProvider.resolvePrincipal(token);
        if (principal == null) {
            return false;
        }
        attributes.put(USER_ID_ATTRIBUTE, principal.userId());
        return true;
    }

    @Override
    public void afterHandshake(ServerHttpRequest request, ServerHttpResponse response,
                               WebSocketHandler wsHandler, Exception exception) {
        // Nothing to clean up: rejected handshakes never reach the handler.
    }

    private String extractToken(ServerHttpRequest request) {
        String authorization = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            return authorization.substring("Bearer ".length()).trim();
        }
        String protocol = request.getHeaders().getFirst("Sec-WebSocket-Protocol");
        if (protocol != null && !protocol.isBlank()) {
            return protocol.split(",")[0].trim();
        }
        return queryParam(request.getURI(), "access_token");
    }

    private static String queryParam(URI uri, String name) {
        String query = uri.getRawQuery();
        if (query == null) {
            return null;
        }
        for (String pair : query.split("&")) {
            int separator = pair.indexOf('=');
            if (separator > 0 && pair.substring(0, separator).equals(name)) {
                return URLDecoder.decode(pair.substring(separator + 1), StandardCharsets.UTF_8);
            }
        }
        return null;
    }
}
