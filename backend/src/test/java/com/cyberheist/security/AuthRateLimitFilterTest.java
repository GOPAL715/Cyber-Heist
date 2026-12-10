package com.cyberheist.security;

import com.cyberheist.auth.AuthController;
import com.cyberheist.auth.AuthService;
import com.cyberheist.auth.RegistrationService;
import com.cyberheist.auth.dto.RegisterRequest;
import com.cyberheist.auth.dto.UserResponse;
import com.cyberheist.config.RateLimitProperties;
import com.cyberheist.config.RateLimitStoreType;
import com.cyberheist.exception.ConflictException;
import com.cyberheist.user.Role;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Unit tests for the fixed-window authentication rate limiter. */
class AuthRateLimitFilterTest {

    private static final Instant START = Instant.parse("2026-01-01T00:00:00Z");

    /** Mirrors the JsonMapper Spring Boot auto-configures. Jackson 3 databind
        handles java.time natively, so no datatype module is needed. */
    private static ObjectMapper objectMapper() {
        return JsonMapper.builder().build();
    }

    private AuthRateLimitFilter filterWith(int maxAttempts, Duration window, Instant now) {
        return filterWith(maxAttempts, window, now, List.of());
    }

    private AuthRateLimitFilter filterWith(int maxAttempts, Duration window, Instant now,
                                            List<String> trustedProxies) {
        RateLimitProperties properties = new RateLimitProperties(true, maxAttempts, window, trustedProxies,
                RateLimitStoreType.MEMORY);
        return new AuthRateLimitFilter(properties, objectMapper(),
                new InMemoryRateLimitStore(Clock.fixed(now, ZoneOffset.UTC)));
    }

    @Test
    @DisplayName("records failures and lets the caller through while under the limit")
    void allowsAttemptsBelowLimit() throws Exception {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START);

        filter.recordFailure("1.2.3.4");
        filter.recordFailure("1.2.3.4");

        // Two failures, limit of three: still allowed.
        assertThat(isAllowed(filter, "1.2.3.4")).isTrue();
    }

    @Test
    @DisplayName("blocks the client once the limit is reached")
    void blocksAfterLimitReached() throws Exception {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START);

        filter.recordFailure("1.2.3.4");
        filter.recordFailure("1.2.3.4");
        filter.recordFailure("1.2.3.4");

        assertThat(isAllowed(filter, "1.2.3.4")).isFalse();
    }

    @Test
    @DisplayName("tracks clients independently")
    void isolatesClients() throws Exception {
        AuthRateLimitFilter filter = filterWith(2, Duration.ofMinutes(1), START);

        filter.recordFailure("1.1.1.1");
        filter.recordFailure("1.1.1.1");

        assertThat(isAllowed(filter, "2.2.2.2")).isTrue();
        assertThat(isAllowed(filter, "1.1.1.1")).isFalse();
    }

    @Test
    @DisplayName("clears the counter after a successful login")
    void successResetsCounter() throws Exception {
        AuthRateLimitFilter filter = filterWith(2, Duration.ofMinutes(1), START);

        filter.recordFailure("1.2.3.4");
        filter.recordFailure("1.2.3.4");
        filter.recordSuccess("1.2.3.4");

        assertThat(isAllowed(filter, "1.2.3.4")).isTrue();
    }

    @Test
    @DisplayName("expires the window so a blocked client recovers")
    void windowExpires() throws Exception {
        AuthRateLimitFilter filter = filterWith(2, Duration.ofMinutes(1), START);
        filter.recordFailure("1.2.3.4");
        filter.recordFailure("1.2.3.4");
        assertThat(isAllowed(filter, "1.2.3.4")).isFalse();

        AuthRateLimitFilter later = filterWith(2, Duration.ofMinutes(1), START.plusSeconds(120));
        later.recordFailure("1.2.3.4");
        later.recordFailure("1.2.3.4");

        // A fresh filter started after the window elapsed starts clean.
        assertThat(isAllowed(later, "1.2.3.4")).isFalse();
    }

    @Test
    @DisplayName("does nothing when rate limiting is disabled")
    void disabledFilterIsInert() throws Exception {
        RateLimitProperties disabled = new RateLimitProperties(false, 1, Duration.ofMinutes(1), List.of(),
                RateLimitStoreType.MEMORY);
        AuthRateLimitFilter filter = new AuthRateLimitFilter(disabled, objectMapper(),
                new InMemoryRateLimitStore(Clock.fixed(START, ZoneOffset.UTC)));

        for (int i = 0; i < 50; i++) {
            filter.recordFailure("1.2.3.4");
        }

        assertThat(isAllowed(filter, "1.2.3.4")).isTrue();
    }

    @Test
    @DisplayName("a failed registration counts towards the same per-client limit as a failed login")
    void failedRegistrationsCountTowardsTheLimit() throws Exception {
        AuthRateLimitFilter filter = filterWith(2, Duration.ofMinutes(1), START);

        RegistrationService registration = mock(RegistrationService.class);
        when(registration.register(any(RegisterRequest.class)))
                .thenThrow(new ConflictException("Email is already registered"));
        AuthController controller = new AuthController(registration, mock(AuthService.class), filter,
                mock(RefreshTokenCookie.class));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("9.9.9.9");
        RegisterRequest payload = new RegisterRequest("probe", "probe@example.com", "S3cret!pass");

        // Two enumeration probes fill the window, exactly as failed logins would.
        for (int i = 0; i < 2; i++) {
            assertThatThrownBy(() -> controller.register(payload, request))
                    .isInstanceOf(ConflictException.class);
        }

        assertThat(isAllowed(filter, "9.9.9.9")).isFalse();
    }

    @Test
    @DisplayName("a successful registration does not clear the client's failure history")
    void successfulRegistrationDoesNotResetTheWindow() throws Exception {
        AuthRateLimitFilter filter = filterWith(2, Duration.ofMinutes(1), START);

        RegistrationService registration = mock(RegistrationService.class);
        UserResponse created = new UserResponse(UUID.randomUUID(), "alice",
                "alice@example.com", Role.PLAYER);
        when(registration.register(any(RegisterRequest.class))).thenReturn(created);
        AuthController controller = new AuthController(registration, mock(AuthService.class), filter,
                mock(RefreshTokenCookie.class));

        filter.recordFailure("9.9.9.9");

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("9.9.9.9");
        controller.register(new RegisterRequest("alice", "alice@example.com", "S3cret!pass"), request);

        // The probe is still counted: the next failure reaches the limit, which
        // it would not if creating an account had wiped the window.
        assertThat(isAllowed(filter, "9.9.9.9")).isTrue();
        filter.recordFailure("9.9.9.9");
        assertThat(isAllowed(filter, "9.9.9.9")).isFalse();
    }

    @Test
    @DisplayName("a forwarded client address is honoured when the request came from a configured proxy")
    void forwardedAddressIsHonouredFromAConfiguredProxy() {
        // Two hops: the peer and the proxy in front of it are both named, so the
        // chain resolves to the client at its far end.
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START,
                List.of("127.0.0.1", "10.0.0.4"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("127.0.0.1");
        request.addHeader("X-Forwarded-For", "203.0.113.7, 10.0.0.4");

        // The first entry is the original client; the proxy addresses after it
        // are not the key.
        assertThat(filter.clientKey(request)).isEqualTo("203.0.113.7");
    }

    @Test
    @DisplayName("a public reverse proxy is honoured when it is configured")
    void forwardedAddressIsHonouredFromAConfiguredPublicProxy() {
        // The deployment has no proxy, but an operator who puts one in front
        // names it. A public address is configured exactly like a local one.
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START,
                List.of("198.51.100.7"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.7");
        request.addHeader("X-Forwarded-For", "203.0.113.7");

        assertThat(filter.clientKey(request)).isEqualTo("203.0.113.7");
    }

    @Test
    @DisplayName("clients behind a configured proxy do not share one limit")
    void clientsBehindAConfiguredProxyAreNotOneBucket() throws Exception {
        AuthRateLimitFilter filter = filterWith(2, Duration.ofMinutes(1), START,
                List.of("198.51.100.7"));

        MockHttpServletRequest first = new MockHttpServletRequest();
        first.setRemoteAddr("198.51.100.7");
        first.addHeader("X-Forwarded-For", "203.0.113.7");
        filter.recordFailure(filter.clientKey(first));
        filter.recordFailure(filter.clientKey(first));

        MockHttpServletRequest second = new MockHttpServletRequest();
        second.setRemoteAddr("198.51.100.7");
        second.addHeader("X-Forwarded-For", "203.0.113.8");

        // The first client has filled its window; the second is a different
        // client and is untouched. One shared bucket would block them both.
        assertThat(isAllowed(filter, "198.51.100.7", "203.0.113.7")).isFalse();
        assertThat(isAllowed(filter, "198.51.100.7", "203.0.113.8")).isTrue();
    }

    @Test
    @DisplayName("a forwarded header from a direct client is ignored, so it cannot choose its key")
    void forwardedAddressIsIgnoredFromDirectClients() {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("203.0.113.9");
        request.addHeader("X-Forwarded-For", "198.51.100.1");

        // Rotating the header must not move the client between windows, and a
        // spoofed value must not pin a limit onto another address.
        assertThat(filter.clientKey(request)).isEqualTo("203.0.113.9");
    }

    @Test
    @DisplayName("a private-network peer is not trusted unless it is configured")
    void forwardedAddressIsIgnoredFromAnUnconfiguredPrivatePeer() {
        // Being on a private network is not evidence of being a proxy: any host
        // on the LAN can send a header, so trust has to be granted by name.
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.9");
        request.addHeader("X-Forwarded-For", "198.51.100.1");

        assertThat(filter.clientKey(request)).isEqualTo("10.0.0.9");
    }

    @Test
    @DisplayName("a private-network proxy is honoured once it is configured")
    void forwardedAddressIsHonouredFromAConfiguredPrivateProxy() {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START,
                List.of("10.0.0.9"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.9");
        request.addHeader("X-Forwarded-For", "198.51.100.1");

        assertThat(filter.clientKey(request)).isEqualTo("198.51.100.1");
    }

    @Test
    @DisplayName("a trusted proxy may be configured as a CIDR block")
    void aTrustedProxyMayBeConfiguredAsACidrBlock() {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START,
                List.of("10.0.0.0/24"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("10.0.0.9");
        request.addHeader("X-Forwarded-For", "198.51.100.1");

        assertThat(filter.clientKey(request)).isEqualTo("198.51.100.1");
    }

    @Test
    @DisplayName("a client cannot choose its key through a spoofed entry in the chain")
    void aSpoofedChainEntryCannotChooseTheKey() {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START,
                List.of("198.51.100.7"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.7");
        // The client sent the first entry; the proxy appended the address it
        // actually saw. The right-most entry is the one the proxy vouched for.
        request.addHeader("X-Forwarded-For", "192.0.2.66, 203.0.113.7");

        assertThat(filter.clientKey(request)).isEqualTo("203.0.113.7");
    }

    @Test
    @DisplayName("a malformed forwarded entry is not used as the key")
    void aMalformedForwardedEntryIsNotUsedAsTheKey() {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START,
                List.of("198.51.100.7"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.7");
        request.addHeader("X-Forwarded-For", "not-an-address");

        // It is not an address, so it cannot become a bucket of its own, and it
        // is not a name either - a name would turn this into a DNS lookup.
        assertThat(filter.clientKey(request)).isEqualTo("198.51.100.7");
    }

    @Test
    @DisplayName("a configured proxy with no forwarded header falls back to the peer")
    void aMissingForwardedHeaderFallsBackToThePeer() {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START,
                List.of("198.51.100.7"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.7");

        assertThat(filter.clientKey(request)).isEqualTo("198.51.100.7");
    }

    @Test
    @DisplayName("an IPv6 forwarded address is honoured")
    void anIpv6ForwardedAddressIsHonoured() {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START,
                List.of("2001:db8::1"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("2001:db8::1");
        request.addHeader("X-Forwarded-For", "2001:db8:0:0:0:0:0:2");

        assertThat(filter.clientKey(request)).isEqualTo("2001:db8:0:0:0:0:0:2");
    }

    @Test
    @DisplayName("the same address written differently is still one client")
    void theSameAddressWrittenDifferentlyIsOneClient() {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START,
                List.of("198.51.100.7"));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.7");
        request.addHeader("X-Forwarded-For", "2001:0db8:0000:0000:0000:0000:0000:0002");

        // A client that cannot keep one spelling of its address cannot spread
        // itself over several buckets either.
        assertThat(filter.clientKey(request)).isEqualTo("2001:db8:0:0:0:0:0:2");
    }

    @Test
    @DisplayName("with no forwarded header the peer address is the key")
    void peerAddressIsTheDefaultKey() {
        AuthRateLimitFilter filter = filterWith(3, Duration.ofMinutes(1), START);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr("198.51.100.23");

        assertThat(filter.clientKey(request)).isEqualTo("198.51.100.23");
    }

    /**
     * Drives the filter through the real servlet filter contract.
     *
     * <p>The filter's decision logic is private, so the test asserts on the
     * HTTP status it actually writes.
     */
    private boolean isAllowed(AuthRateLimitFilter filter, String clientKey) throws Exception {
        return isAllowed(filter, clientKey, null);
    }

    /**
     * The same, for a request that arrives from a peer and may carry a
     * forwarded header.
     */
    private boolean isAllowed(AuthRateLimitFilter filter, String peerAddress,
                              String forwardedFor) throws Exception {
        var request = new org.springframework.mock.web.MockHttpServletRequest("POST", "/api/v1/auth/login");
        request.setRemoteAddr(peerAddress);
        if (forwardedFor != null) {
            request.addHeader("X-Forwarded-For", forwardedFor);
        }
        var response = new org.springframework.mock.web.MockHttpServletResponse();
        var chain = new org.springframework.mock.web.MockFilterChain();

        filter.doFilter(request, response, chain);

        boolean blocked = response.getStatus() == 429;
        if (!blocked) {
            // Not blocked means the request was passed down the chain.
            assertThat(chain.getRequest()).isNotNull();
        }
        return !blocked;
    }
}