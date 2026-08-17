package com.saathi.common.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.saathi.common.dto.ApiResponse;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RateLimitingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitingFilter.class);

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final boolean enabled;
    private final Map<String, InMemoryCounter> inMemoryStore = new ConcurrentHashMap<>();

    public RateLimitingFilter(
            @Autowired(required = false) StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper,
            @Value("${saathi.rate-limiting.enabled:true}") boolean enabled) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.enabled = enabled;
    }

    public void clearInMemoryStore() {
        inMemoryStore.clear();
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        if (!enabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        String method = request.getMethod();

        int limit = getRateLimitForEndpoint(path, method);
        if (limit > 0) {
            String clientIp = getClientIp(request);
            String bucketKey = "rate_limit:" + path.replace("/", "_") + ":" + clientIp;

            boolean allowed = checkRateLimit(bucketKey, limit, 60);
            if (!allowed) {
                log.warn("Rate limit exceeded for IP {} on endpoint {} {}", clientIp, method, path);
                response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                ApiResponse<Void> apiResponse = ApiResponse.error("Rate limit exceeded. Please try again in a few moments.");
                response.getWriter().write(objectMapper.writeValueAsString(apiResponse));
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private int getRateLimitForEndpoint(String path, String method) {
        if ("POST".equalsIgnoreCase(method)) {
            if (path.equals("/api/auth/login")) return 15;
            if (path.equals("/api/auth/register")) return 10;
            if (path.equals("/api/auth/refresh")) return 30;
            if (path.startsWith("/api/partners/requests")) return 25;
            if (path.contains("/shared/invite")) return 25;
        }
        return 0; // No strict rate limiting for other endpoints
    }

    private boolean checkRateLimit(String key, int maxRequests, int windowSeconds) {
        if (redisTemplate != null) {
            try {
                Long current = redisTemplate.opsForValue().increment(key);
                if (current != null && current == 1) {
                    redisTemplate.expire(key, windowSeconds, TimeUnit.SECONDS);
                }
                return current != null && current <= maxRequests;
            } catch (Exception e) {
                log.debug("Redis rate limiting unavailable, falling back to in-memory: {}", e.getMessage());
            }
        }

        // In-memory fallback
        long now = System.currentTimeMillis();
        InMemoryCounter counter = inMemoryStore.compute(key, (k, v) -> {
            if (v == null || now > v.expiresAt) {
                return new InMemoryCounter(1, now + (windowSeconds * 1000L));
            }
            v.count++;
            return v;
        });

        // Periodic cleanup of expired entries
        if (inMemoryStore.size() > 5000) {
            inMemoryStore.entrySet().removeIf(entry -> now > entry.getValue().expiresAt);
        }

        return counter.count <= maxRequests;
    }

    private String getClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isBlank()) {
            return xForwardedFor.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private static class InMemoryCounter {
        int count;
        long expiresAt;

        InMemoryCounter(int count, long expiresAt) {
            this.count = count;
            this.expiresAt = expiresAt;
        }
    }
}
