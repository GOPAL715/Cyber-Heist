package com.cyberheist.duel.ws;

import java.util.List;
import org.springframework.web.socket.WebSocketHandler;
import org.springframework.web.socket.server.support.DefaultHandshakeHandler;

/**
 * Selects the client's first requested subprotocol (Phase 126).
 *
 * <p>Browser clients put their access token in
 * {@code Sec-WebSocket-Protocol} (see {@link DuelSocket} on the
 * frontend and {@link DuelHandshakeInterceptor} here). Browsers
 * refuse the upgrade unless the 101 response selects one of the
 * offered subprotocols - Chrome fails with "no response was
 * received" - but the default handler only selects from a static
 * supported list, which cannot contain a per-user token, so it
 * selected nothing and every real browser connection failed while
 * header-authenticated test clients (which do not enforce
 * selection) passed. Echoing the first requested protocol is the
 * standard negotiation for token-in-subprotocol auth; the value
 * is already known to the client that sent it.
 */
public class TokenSubProtocolHandshakeHandler extends DefaultHandshakeHandler {

    @Override
    protected String selectProtocol(List<String> requestedProtocols, WebSocketHandler handler) {
        return requestedProtocols.isEmpty() ? null : requestedProtocols.get(0);
    }
}
