package com.ecommerce.project.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 2)
public class RateLimitFilter extends OncePerRequestFilter {

    @Value("${app.rate-limit.enabled:true}")
    private boolean enabled;

    private static final long WINDOW_MS = 60_000L;
    private static final int AUTH_LIMIT = 60;
    private static final int ORDER_LIMIT = 240;

    private static class Bucket {
        volatile long windowStart;
        final AtomicInteger count = new AtomicInteger(0);

        Bucket(long windowStart) {
            this.windowStart = windowStart;
        }
    }

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        if (!enabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String uri = request.getRequestURI();
        if (uri == null || (!uri.startsWith("/api/auth/") && !uri.startsWith("/api/v1/orders"))) {
            filterChain.doFilter(request, response);
            return;
        }

        int limit = uri.startsWith("/api/auth/") ? AUTH_LIMIT : ORDER_LIMIT;
        String ip = request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
        String key = ip + ":" + (uri.startsWith("/api/auth/") ? "auth" : "v1");

        long now = System.currentTimeMillis();
        Bucket bucket = buckets.computeIfAbsent(key, k -> new Bucket(now));
        synchronized (bucket) {
            if (now - bucket.windowStart >= WINDOW_MS) {
                bucket.windowStart = now;
                bucket.count.set(0);
            }
            if (bucket.count.incrementAndGet() > limit) {
                String requestId = RequestIdFilter.resolveRequestId(request);
                response.setStatus(429);
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                objectMapper.writeValue(response.getOutputStream(), Map.of(
                        "error", Map.of(
                                "code", "RATE_LIMIT_EXCEEDED",
                                "message", "Too many requests. Please wait a moment and try again.",
                                "requestId", requestId
                        )
                ));
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
