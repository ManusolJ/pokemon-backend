package com.poketeambuilder.configuration;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Where the auth rate limiter reads the client address from, bound from {@code app.rate-limit}.
 *
 * @param clientIpHeader header carrying the real client address, set by the edge proxy in front
 * of the app ({@code CF-Connecting-IP} behind Cloudflare). Blank to use the socket address.
 * @param trustedProxies addresses or CIDR ranges the proxy connects from. The header is only
 * believed on requests from one of these: anything else that can reach the app directly could
 * otherwise set it to any value and get a fresh rate-limit budget per request.
 */
@ConfigurationProperties("app.rate-limit")
public record RateLimitProperties(String clientIpHeader, List<String> trustedProxies) {

    public RateLimitProperties {
        trustedProxies = trustedProxies == null ? List.of() : List.copyOf(trustedProxies);
    }
}
