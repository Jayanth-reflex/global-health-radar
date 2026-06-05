package com.ghr.gateway.ratelimit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-client-IP token-bucket rate limiter at the edge. In-memory (single-instance per ADR-0001/0003);
 * a distributed limiter would be added only with horizontal scale, which is out of scope. Exceeding
 * the bucket yields a 429 RFC 9457 ProblemDetail.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private static final String PROBLEM_JSON = """
            {"type":"about:blank","title":"Too Many Requests","status":429,\
            "detail":"Rate limit exceeded. Slow down and retry."}""";

    private final double capacity;
    private final double refillPerSecond;
    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimitFilter(double capacity, double refillPerSecond) {
        this.capacity = capacity;
        this.refillPerSecond = refillPerSecond;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        Bucket bucket = buckets.computeIfAbsent(clientIp(request), k -> new Bucket(capacity));
        if (bucket.tryConsume(capacity, refillPerSecond)) {
            chain.doFilter(request, response);
        } else {
            response.setStatus(429);
            response.setContentType("application/problem+json");
            response.getWriter().write(PROBLEM_JSON);
        }
    }

    private static String clientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }

    /** Lazily-refilled token bucket. */
    private static final class Bucket {
        private double tokens;
        private long lastNanos;

        Bucket(double initialTokens) {
            this.tokens = initialTokens;
            this.lastNanos = System.nanoTime();
        }

        synchronized boolean tryConsume(double capacity, double refillPerSecond) {
            long now = System.nanoTime();
            double elapsedSeconds = (now - lastNanos) / 1_000_000_000.0;
            tokens = Math.min(capacity, tokens + elapsedSeconds * refillPerSecond);
            lastNanos = now;
            if (tokens >= 1.0) {
                tokens -= 1.0;
                return true;
            }
            return false;
        }
    }
}
