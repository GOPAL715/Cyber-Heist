package com.cyberheist.security;

import com.cyberheist.common.ApiErrorResponse;
import com.cyberheist.config.RateLimitProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fixed-window rate limiter for the authentication endpoints.
 *
 * <p>Guards credential stuffing and username enumeration. Keyed by client IP,
 * tracked in memory: adequate for a single Phase 1 instance. Horizontal
 * scaling would move this state to a shared store.
 *
 * <p>Only failed attempts are counted, so a legitimate user who signs in
 * correctly is never locked out by their own history.
 */
@Component
public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(AuthRateLimitFilter.class);

    /** The header a reverse proxy puts the original client address in. */
    private static final String FORWARDED_FOR = "X-Forwarded-For";

    /** The key used when the request carries no usable peer address at all. */
    private static final String UNKNOWN_CLIENT = "unknown";

    /**
     * An IPv4 literal, by shape. The octets are range-checked separately, so
     * only a real address ever reaches the parser.
     */
    private static final Pattern IPV4_LITERAL = Pattern.compile("(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})");

    /**
     * An IPv6 literal, by shape. Deliberately narrower than the full grammar:
     * an embedded IPv4 tail and a zone id are not accepted, because neither is
     * needed to key a rate limit and both make the value harder to reason
     * about.
     */
    private static final Pattern IPV6_LITERAL = Pattern.compile("([0-9A-Fa-f]{0,4}:){2,7}[0-9A-Fa-f]{0,4}");

    private final RateLimitProperties properties;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final List<TrustedProxy> trustedProxies;
    private final Map<String, Window> windows = new ConcurrentHashMap<>();

    @Autowired
    public AuthRateLimitFilter(RateLimitProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, Clock.systemUTC());
    }

    AuthRateLimitFilter(RateLimitProperties properties, ObjectMapper objectMapper, Clock clock) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.trustedProxies = parseTrustedProxies(properties.trustedProxies());
    }

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        if (!properties.enabled()) {
            return true;
        }
        String path = request.getRequestURI();
        return !("/api/v1/auth/login".equals(path) || "/api/v1/auth/register".equals(path));
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        String clientKey = clientKey(request);
        if (isBlocked(clientKey)) {
            log.warn("Rate limit exceeded for {} on {}", clientKey, request.getRequestURI());
            writeTooManyRequests(response, request);
            return;
        }
        filterChain.doFilter(request, response);
    }

    /** Records a failed attempt for this client. */
    public void recordFailure(String clientKey) {
        if (!properties.enabled()) {
            return;
        }
        windows.compute(clientKey, (key, existing) -> {
            Instant now = clock.instant();
            if (existing == null || existing.isExpired(now, properties.window())) {
                return new Window(now, new AtomicInteger(1));
            }
            existing.attempts().incrementAndGet();
            return existing;
        });
    }

    /** Clears the failure history, called after a successful login. */
    public void recordSuccess(String clientKey) {
        windows.remove(clientKey);
    }

    private boolean isBlocked(String clientKey) {
        Window window = windows.get(clientKey);
        if (window == null) {
            return false;
        }
        if (window.isExpired(clock.instant(), properties.window())) {
            windows.remove(clientKey, window);
            return false;
        }
        return window.attempts().get() >= properties.maxAttempts();
    }

    private void writeTooManyRequests(HttpServletResponse response, HttpServletRequest request) throws IOException {
        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), ApiErrorResponse.of(
                "Too many attempts. Please try again later.",
                request.getRequestURI()));
    }

    /**
     * The key one client is limited under.
     *
     * <p>By default that is the peer address, because the deployment this ships
     * in has no reverse proxy: the client talks to the API directly. A request
     * carrying {@code X-Forwarded-For} from a peer that is <em>not</em> a
     * configured trusted proxy has its header ignored, so a direct client cannot
     * choose its own key by sending the header, nor pin a limit onto somebody
     * else's address.
     *
     * <p>When the peer <em>is</em> a configured trusted proxy the header is read.
     * It is a chain: the original client first, then the proxies that relayed it.
     * The client is the right-most entry that is not itself a trusted proxy —
     * everything to the right of it was added by a proxy we trust, and
     * everything to the left was supplied by the client and cannot be believed.
     * A malformed entry is skipped rather than used as a key.
     */
    public String clientKey(HttpServletRequest request) {
        String peer = request.getRemoteAddr();
        if (peer == null || peer.isBlank()) {
            return UNKNOWN_CLIENT;
        }
        String forwarded = request.getHeader(FORWARDED_FOR);

        if (!isTrustedProxy(peer)) {
            if (forwarded != null && !forwarded.isBlank()) {
                // Say so rather than ignoring it silently: a proxy that is not
                // configured puts every client behind it in one shared bucket,
                // and this is the only place that misconfiguration shows up.
                log.info("Ignoring {} from untrusted peer {}; configure the proxy under "
                        + "app.security.rate-limit.trusted-proxies, or every client behind it "
                        + "shares one limit", FORWARDED_FOR, peer);
            }
            return canonical(peer);
        }

        if (forwarded == null || forwarded.isBlank()) {
            return canonical(peer);
        }

        String[] chain = forwarded.split(",");
        for (int i = chain.length - 1; i >= 0; i--) {
            String candidate = chain[i].trim();
            if (candidate.isEmpty()) {
                continue;
            }
            InetAddress address = literalAddress(candidate);
            if (address == null) {
                // Not an address at all, so not a key: a malformed entry must
                // not become a bucket of its own.
                continue;
            }
            if (!isTrustedProxy(address)) {
                return address.getHostAddress();
            }
        }
        // Every entry was a trusted proxy or unusable, so the chain says nothing
        // about a different client.
        return canonical(peer);
    }

    /** Whether a peer address is one of the configured trusted proxies. */
    private boolean isTrustedProxy(String address) {
        InetAddress parsed = literalAddress(address);
        return parsed != null && isTrustedProxy(parsed);
    }

    private boolean isTrustedProxy(InetAddress address) {
        for (TrustedProxy proxy : trustedProxies) {
            if (proxy.matches(address.getAddress())) {
                return true;
            }
        }
        return false;
    }

    /**
     * The canonical form of an address, so the same client cannot spread itself
     * over several buckets by writing its address differently.
     */
    private static String canonical(String address) {
        InetAddress parsed = literalAddress(address);
        return parsed == null ? address.trim() : parsed.getHostAddress();
    }

    /**
     * Parses an IP literal, and only a literal.
     *
     * <p>{@link InetAddress#getByName} resolves a name it is handed, so passing
     * an unvalidated header value to it would turn a client-supplied string into
     * a DNS lookup inside the request path. The shape is therefore checked
     * first, and only something that is already an address reaches the parser.
     */
    private static InetAddress literalAddress(String value) {
        if (value == null) {
            return null;
        }
        String candidate = value.trim();
        if (candidate.isEmpty()) {
            return null;
        }
        if (candidate.indexOf(':') >= 0) {
            if (!IPV6_LITERAL.matcher(candidate).matches()) {
                return null;
            }
        } else {
            Matcher matcher = IPV4_LITERAL.matcher(candidate);
            if (!matcher.matches()) {
                return null;
            }
            for (int group = 1; group <= 4; group++) {
                if (Integer.parseInt(matcher.group(group)) > 255) {
                    return null;
                }
            }
        }
        try {
            return InetAddress.getByName(candidate);
        } catch (UnknownHostException ex) {
            return null;
        }
    }

    /**
     * Reads the configured trusted proxies.
     *
     * <p>Each entry is an address or an address with a prefix length. An entry
     * that is neither is refused rather than guessed at, so a typo cannot
     * quietly widen the trust.
     */
    private static List<TrustedProxy> parseTrustedProxies(List<String> configured) {
        List<TrustedProxy> parsed = new ArrayList<>();
        for (String entry : configured) {
            if (entry == null || entry.isBlank()) {
                continue;
            }
            String value = entry.trim();
            int slash = value.indexOf('/');
            InetAddress address = literalAddress(slash < 0 ? value : value.substring(0, slash).trim());
            int prefix = address == null ? -1 : address.getAddress().length * 8;
            if (slash >= 0) {
                try {
                    prefix = Integer.parseInt(value.substring(slash + 1).trim());
                } catch (NumberFormatException ex) {
                    prefix = -1;
                }
            }
            if (address == null || prefix < 0 || prefix > address.getAddress().length * 8) {
                log.warn("Ignoring trusted proxy '{}': not an address and prefix length", value);
                continue;
            }
            parsed.add(new TrustedProxy(address.getAddress(), prefix));
        }
        return List.copyOf(parsed);
    }

    /**
     * One configured trusted proxy: an address, and how many leading bits of it
     * must match.
     */
    private record TrustedProxy(byte[] address, int prefixBits) {

        boolean matches(byte[] candidate) {
            if (candidate == null || candidate.length != address.length) {
                return false;
            }
            int wholeBytes = prefixBits / 8;
            for (int i = 0; i < wholeBytes; i++) {
                if (address[i] != candidate[i]) {
                    return false;
                }
            }
            int remainingBits = prefixBits % 8;
            if (remainingBits == 0) {
                return true;
            }
            int mask = (0xFF << (8 - remainingBits)) & 0xFF;
            return (address[wholeBytes] & mask) == (candidate[wholeBytes] & mask);
        }
    }

    /** Small mutable counter plus the instant the current window opened. */
    private record Window(Instant startedAt, AtomicInteger attempts) {
        boolean isExpired(Instant now, Duration window) {
            return Duration.between(startedAt, now).compareTo(window) >= 0;
        }
    }
}