package com.poketeambuilder.infrastructure.security;

import com.poketeambuilder.configuration.RateLimitProperties;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.security.web.util.matcher.IpAddressMatcher;

import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;

import lombok.extern.slf4j.Slf4j;

/**
 * Works out which client a request came from, for rate limiting.
 *
 * <p>Behind Cloudflare every request reaches the app from the tunnel, so the real client is in a
 * header the edge sets ({@code CF-Connecting-IP}). That header is only believed when the request
 * comes from a configured proxy address: other containers on the same Docker network can reach
 * the app directly, and a header they set themselves would let them pick a new "client" on
 * every request and never run out of rate-limit budget.</p>
 */
@Slf4j
@Component
public class ClientAddressResolver {

    /** Bounds the set of untrusted senders already warned about, so it can't grow without limit. */
    private static final int MAX_WARNED_ADDRESSES = 100;

    private final String clientIpHeader;
    private final List<IpAddressMatcher> trustedProxies;
    private final Set<String> warnedAddresses = ConcurrentHashMap.newKeySet();

    public ClientAddressResolver(RateLimitProperties properties) {
        String header = properties.clientIpHeader();
        this.clientIpHeader = header == null || header.isBlank() ? null : header.trim();
        this.trustedProxies = properties.trustedProxies().stream()
                .map(String::trim)
                .filter(address -> !address.isEmpty())
                .map(IpAddressMatcher::new)
                .toList();

        if (this.clientIpHeader != null && this.trustedProxies.isEmpty()) {
            throw new IllegalStateException("app.rate-limit.client-ip-header is set to '" + this.clientIpHeader
                    + "' but app.rate-limit.trusted-proxies is empty, so the header would never be used "
                    + "and every client would share the proxy's rate limit. List the proxy's address.");
        }
    }

    /** The client's address: the proxy's header when a trusted proxy sent the request, else the socket peer. */
    public String resolve(HttpServletRequest request) {
        String peer = request.getRemoteAddr();
        if (clientIpHeader == null) {
            return peer;
        }

        String forwarded = request.getHeader(clientIpHeader);
        if (forwarded == null || forwarded.isBlank()) {
            return peer;
        }
        if (isTrustedProxy(peer)) {
            return forwarded.trim();
        }

        warnOnce(peer);
        return peer;
    }

    private boolean isTrustedProxy(String address) {
        return trustedProxies.stream().anyMatch(proxy -> proxy.matches(address));
    }

    /**
     * Logs the first header from each untrusted sender. Either something on the network is trying
     * it on, or the proxy's address changed and {@code trusted-proxies} needs updating: both are
     * worth seeing once.
     */
    private void warnOnce(String peer) {
        if (warnedAddresses.size() < MAX_WARNED_ADDRESSES && warnedAddresses.add(peer)) {
            log.warn("Ignoring {} from {}: not a trusted proxy (app.rate-limit.trusted-proxies)", clientIpHeader, peer);
        }
    }
}
