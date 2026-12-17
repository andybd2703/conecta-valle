package com.conectavalle.backend.security.ratelimit;

import com.conectavalle.backend.common.exception.ApiError;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

public class AuthRateLimitFilter extends OncePerRequestFilter {

    private static final Set<String> PROTECTED_PATHS = Set.of(
            "/api/v1/auth/login",
            "/api/v1/auth/register",
            "/api/v1/auth/refresh");

    private static final int CLEANUP_INTERVAL = 256;

    private final JsonMapper jsonMapper;
    private final boolean enabled;
    private final int maxRequests;
    private final long windowMillis;
    private final Clock clock;
    private final ConcurrentHashMap<String, Deque<Long>> buckets = new ConcurrentHashMap<>();
    private final AtomicInteger cleanupCounter = new AtomicInteger(0);

    public AuthRateLimitFilter(
            JsonMapper jsonMapper,
            boolean enabled,
            int maxRequests,
            long windowSeconds) {
        this(jsonMapper, enabled, maxRequests, windowSeconds, Clock.systemUTC());
    }

    public AuthRateLimitFilter(
            JsonMapper jsonMapper,
            boolean enabled,
            int maxRequests,
            long windowSeconds,
            Clock clock) {
        this.jsonMapper = jsonMapper;
        this.enabled = enabled;
        this.maxRequests = Math.max(1, maxRequests);
        this.windowMillis = Math.max(1L, windowSeconds) * 1000L;
        this.clock = clock;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        if (!enabled || !HttpMethod.POST.matches(request.getMethod())) {
            return true;
        }
        return !PROTECTED_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        long now = clock.millis();
        String clientIp = request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
        String key = clientIp + "|" + request.getRequestURI();

        long retryAfterSeconds = tryConsume(key, now);

        if (cleanupCounter.incrementAndGet() % CLEANUP_INTERVAL == 0) {
            evictExpired(now);
        }

        if (retryAfterSeconds > 0) {
            writeTooManyRequests(request, response, retryAfterSeconds);
            return;
        }

        filterChain.doFilter(request, response);
    }

    private long tryConsume(String key, long now) {
        Deque<Long> timestamps = buckets.computeIfAbsent(key, ignored -> new ArrayDeque<>());
        long cutoff = now - windowMillis;

        synchronized (timestamps) {
            while (!timestamps.isEmpty() && timestamps.peekFirst() <= cutoff) {
                timestamps.pollFirst();
            }

            if (timestamps.size() >= maxRequests) {
                long oldest = timestamps.peekFirst();
                long remainingMillis = Math.max(1000L, (oldest + windowMillis) - now);
                return (remainingMillis + 999L) / 1000L;
            }

            timestamps.addLast(now);
            return 0L;
        }
    }

    private void evictExpired(long now) {
        long cutoff = now - windowMillis;
        buckets.entrySet().removeIf(entry -> {
            Deque<Long> deque = entry.getValue();
            synchronized (deque) {
                while (!deque.isEmpty() && deque.peekFirst() <= cutoff) {
                    deque.pollFirst();
                }
                return deque.isEmpty();
            }
        });
    }

    private void writeTooManyRequests(
            HttpServletRequest request,
            HttpServletResponse response,
            long retryAfterSeconds) throws IOException {

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader(HttpHeaders.RETRY_AFTER, String.valueOf(retryAfterSeconds));
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");

        ApiError error = new ApiError(
                Instant.now(clock),
                HttpStatus.TOO_MANY_REQUESTS.value(),
                "Demasiadas solicitudes. Intenta de nuevo más tarde.",
                request.getRequestURI(),
                Map.of());

        jsonMapper.writeValue(response.getOutputStream(), error);
    }
}
