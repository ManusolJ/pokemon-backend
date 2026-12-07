package com.poketeambuilder.infrastructure.security;

import java.util.List;

import com.poketeambuilder.configuration.RateLimitProperties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;

import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.assertj.core.api.Assertions.assertThat;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.anyString;

/** Guards the separate budgets of each rate-limited endpoint group. */
class AuthRateLimitFilterTest {

    private static final String HEADER = "CF-Connecting-IP";
    private static final String PROXY = "172.20.0.1";

    private SecurityErrorWriter errorWriter;
    private AuthRateLimitFilter filter;

    @BeforeEach
    void setUp() {
        errorWriter = mock(SecurityErrorWriter.class);
        RateLimitProperties properties = new RateLimitProperties(HEADER, List.of(PROXY));
        filter = new AuthRateLimitFilter(errorWriter, new ClientAddressResolver(properties));
    }

    @Test
    @DisplayName("Contact allows 3 messages per IP, then answers 429 with Retry-After")
    void contactIsLimitedToThree() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertThat(send("/api/contact", "1.1.1.1").passed()).isTrue();
        }

        Result fourth = send("/api/contact", "1.1.1.1");

        assertThat(fourth.passed()).isFalse();
        assertThat(Long.parseLong(fourth.response().getHeader("Retry-After"))).isPositive();
        verify(errorWriter).write(any(), any(), eq(HttpStatus.TOO_MANY_REQUESTS), anyString());
    }

    @Test
    @DisplayName("Using up the contact budget doesn't block login")
    void contactDoesNotLockOutLogin() throws Exception {
        for (int i = 0; i < 4; i++) {
            send("/api/contact", "2.2.2.2");
        }

        assertThat(send("/api/auth/login", "2.2.2.2").passed()).isTrue();
    }

    @Test
    @DisplayName("Using up the login budget doesn't block session refresh")
    void loginDoesNotLockOutRefresh() throws Exception {
        for (int i = 0; i < 10; i++) {
            assertThat(send("/api/auth/login", "3.3.3.3").passed()).isTrue();
        }

        assertThat(send("/api/auth/login", "3.3.3.3").passed()).isFalse();
        assertThat(send("/api/auth/refresh", "3.3.3.3").passed()).isTrue();
    }

    @Test
    @DisplayName("Refresh allows 30 per minute per IP")
    void refreshHasItsOwnHigherBudget() throws Exception {
        for (int i = 0; i < 30; i++) {
            assertThat(send("/api/auth/refresh", "4.4.4.4").passed()).isTrue();
        }

        assertThat(send("/api/auth/refresh", "4.4.4.4").passed()).isFalse();
    }

    @Test
    @DisplayName("Password reset emails are limited like contact messages")
    void passwordResetMailIsLimited() throws Exception {
        for (int i = 0; i < 3; i++) {
            assertThat(send("/api/auth/password-reset-request", "5.5.5.5").passed()).isTrue();
        }

        assertThat(send("/api/auth/password-reset-request", "5.5.5.5").passed()).isFalse();
        assertThat(send("/api/auth/password-reset", "5.5.5.5").passed()).isTrue();
    }

    @Test
    @DisplayName("Each client address has its own budget")
    void budgetsArePerAddress() throws Exception {
        for (int i = 0; i < 3; i++) {
            send("/api/contact", "6.6.6.6");
        }

        assertThat(send("/api/contact", "6.6.6.6").passed()).isFalse();
        assertThat(send("/api/contact", "7.7.7.7").passed()).isTrue();
    }

    @Test
    @DisplayName("Other paths are not rate limited")
    void otherPathsPassThrough() throws Exception {
        for (int i = 0; i < 50; i++) {
            assertThat(send("/api/pokemon/filter", "8.8.8.8").passed()).isTrue();
        }

        verify(errorWriter, never()).write(any(), any(), any(), anyString());
    }

    @Test
    @DisplayName("Without the header, the socket address is the key")
    void fallsBackToRemoteAddress() throws Exception {
        for (int i = 0; i < 3; i++) {
            send("/api/contact", null);
        }

        assertThat(send("/api/contact", null).passed()).isFalse();
        verify(errorWriter, times(1)).write(any(), any(), eq(HttpStatus.TOO_MANY_REQUESTS), anyString());
    }

    private Result send(String path, String clientIp) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", path);
        request.setRemoteAddr(PROXY);
        if (clientIp != null) {
            request.addHeader(HEADER, clientIp);
        }

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        return new Result(chain.getRequest() != null, response);
    }

    private record Result(boolean passed, MockHttpServletResponse response) {}
}
