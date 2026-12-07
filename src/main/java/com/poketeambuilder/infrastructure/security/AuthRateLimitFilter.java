package com.poketeambuilder.infrastructure.security;

import java.io.IOException;

import java.time.Duration;

import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import com.poketeambuilder.configuration.RateLimitProperties;

import org.springframework.http.HttpStatus;

import org.springframework.stereotype.Component;

import org.springframework.web.filter.OncePerRequestFilter;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;

import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import lombok.RequiredArgsConstructor;

/**
 * Per-IP rate limits on the abuse-prone unauthenticated endpoints, one budget per endpoint
 * group so that using one never locks a client out of another:
 *
 * <ul>
 *   <li><b>session</b> ({@code /api/auth/refresh}, {@code /api/auth/logout}): 30 per minute. A
 *       stolen refresh token can't be guessed, so this only has to stop floods, and several tabs
 *       or users behind one NAT renew sessions often.</li>
 *   <li><b>password-reset-mail</b> ({@code /api/auth/password-reset-request}) and <b>contact</b>
 *       ({@code /api/contact}): 3 per 15 minutes and 10 per day. Each request sends an email, so
 *       the daily cap bounds what one address can make the server send.</li>
 *   <li><b>auth</b> (the rest of {@code /api/auth/}: login, register, password reset): 10 per
 *       minute, against password guessing.</li>
 * </ul>
 *
 * <p>Backed by a Caffeine cache of Bucket4j token buckets keyed by group and client address,
 * evicted after a day of inactivity so the daily caps hold. Returns a JSON 429 with a
 * {@code Retry-After} header when the bucket is empty.</p>
 */
@Component
@RequiredArgsConstructor
public class AuthRateLimitFilter extends OncePerRequestFilter {

    /** Rules are matched in order, so the specific {@code /api/auth/...} paths come before {@code /api/auth/}. */
    private static final List<Rule> RULES = List.of(
        new Rule("session", List.of("/api/auth/refresh", "/api/auth/logout"), AuthRateLimitFilter::sessionBucket),
        new Rule("password-reset-mail", List.of("/api/auth/password-reset-request"), AuthRateLimitFilter::mailBucket),
        new Rule("contact", List.of("/api/contact"), AuthRateLimitFilter::mailBucket),
        new Rule("auth", List.of("/api/auth/"), AuthRateLimitFilter::authBucket)
    );

    private final SecurityErrorWriter errorWriter;
    private final RateLimitProperties rateLimitProperties;

    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
        .expireAfterAccess(Duration.ofDays(1))
        .maximumSize(50_000)
        .build();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        Optional<Rule> rule = ruleFor(request.getRequestURI());

        if (rule.isEmpty()) {
            filterChain.doFilter(request, response);
            return;
        }

        String key = rule.get().name() + "|" + clientKey(request);
        Bucket bucket = buckets.get(key, k -> rule.get().bucket().get());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);

        if (probe.isConsumed()) {
            filterChain.doFilter(request, response);
            return;
        }

        long retryAfterSeconds = Math.max(1, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1);
        response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));

        errorWriter.write(request, response, HttpStatus.TOO_MANY_REQUESTS,
            "Rate limit exceeded. Please try again later.");
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return ruleFor(request.getRequestURI()).isEmpty();
    }

    private static Optional<Rule> ruleFor(String uri) {
        return RULES.stream()
            .filter(rule -> rule.pathPrefixes().stream().anyMatch(uri::startsWith))
            .findFirst();
    }

    private String clientKey(HttpServletRequest request) {
        String header = rateLimitProperties.clientIpHeader();

        if (header != null && !header.isBlank()) {
            String value = request.getHeader(header);
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }

        return request.getRemoteAddr();
    }

    private static Bucket authBucket() {
        return Bucket.builder()
            .addLimit(limit -> limit.capacity(10).refillGreedy(10, Duration.ofMinutes(1)))
            .build();
    }

    private static Bucket sessionBucket() {
        return Bucket.builder()
            .addLimit(limit -> limit.capacity(30).refillGreedy(30, Duration.ofMinutes(1)))
            .build();
    }

    private static Bucket mailBucket() {
        return Bucket.builder()
            .addLimit(limit -> limit.capacity(3).refillGreedy(3, Duration.ofMinutes(15)))
            .addLimit(limit -> limit.capacity(10).refillIntervally(10, Duration.ofDays(1)))
            .build();
    }

    private record Rule(String name, List<String> pathPrefixes, Supplier<Bucket> bucket) {}
}
