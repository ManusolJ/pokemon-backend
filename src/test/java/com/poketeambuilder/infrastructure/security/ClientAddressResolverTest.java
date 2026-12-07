package com.poketeambuilder.infrastructure.security;

import com.poketeambuilder.configuration.RateLimitProperties;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The client-address header is only believed from the proxy. Anything else that can reach the app
 * could otherwise claim a new address per request and never run out of rate-limit budget.
 */
class ClientAddressResolverTest {

    private static final String HEADER = "CF-Connecting-IP";

    private final ClientAddressResolver resolver =
            new ClientAddressResolver(new RateLimitProperties(HEADER, List.of("172.20.0.1", "10.0.0.0/8")));

    @Test
    @DisplayName("A request from the proxy is attributed to the client in the header")
    void trustsTheProxy() {
        assertThat(resolver.resolve(request("172.20.0.1", "203.0.113.7"))).isEqualTo("203.0.113.7");
        assertThat(resolver.resolve(request("10.4.5.6", "203.0.113.8"))).isEqualTo("203.0.113.8");
    }

    @Test
    @DisplayName("Another container on the network can't choose its own address with the header")
    void ignoresTheHeaderFromAnyoneElse() {
        assertThat(resolver.resolve(request("172.20.0.9", "203.0.113.7"))).isEqualTo("172.20.0.9");
    }

    @Test
    @DisplayName("A proxy request without the header falls back to the proxy's own address")
    void fallsBackWithoutTheHeader() {
        assertThat(resolver.resolve(request("172.20.0.1", null))).isEqualTo("172.20.0.1");
    }

    @Test
    @DisplayName("With no header configured, the socket address is used")
    void usesTheSocketAddressWithoutAHeader() {
        ClientAddressResolver direct = new ClientAddressResolver(new RateLimitProperties("", List.of()));

        assertThat(direct.resolve(request("198.51.100.2", "203.0.113.7"))).isEqualTo("198.51.100.2");
    }

    @Test
    @DisplayName("A header without trusted proxies is refused at startup rather than silently ignored")
    void refusesAHeaderWithoutProxies() {
        assertThatThrownBy(() -> new ClientAddressResolver(new RateLimitProperties(HEADER, List.of())))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("trusted-proxies");
    }

    private static MockHttpServletRequest request(String peer, String forwarded) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRemoteAddr(peer);
        if (forwarded != null) {
            request.addHeader(HEADER, forwarded);
        }
        return request;
    }
}
