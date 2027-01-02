package com.example.smartsocietyai.security.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;

@Component
public class RedisRateLimitInterceptor implements HandlerInterceptor {
    private final StringRedisTemplate redis;
    private final RateLimitProperties properties;

    public RedisRateLimitInterceptor(StringRedisTemplate redis, RateLimitProperties properties) {
        this.redis = redis;
        this.properties = properties;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        if (!properties.isEnabled()) return true;

        String path = request.getRequestURI();
        String ip = clientIp(request);
        try {
            if (path.equals("/api/auth/login")) {
                enforce("login:ip:" + digest(ip), properties.getLoginIpRequests(),
                        properties.getLoginWindowSeconds(), response);
                return true;
            }
            if (!path.startsWith("/api/ai/")) return true;

            enforce("ai:ip:" + digest(ip), properties.getIpRequests(),
                    properties.getIpWindowSeconds(), response);

            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()
                    && authentication.getName() != null
                    && !authentication.getName().equals("anonymousUser")) {
                enforce("ai:user:" + digest(authentication.getName()), properties.getUserRequests(),
                        properties.getUserWindowSeconds(), response);
            }
            return true;
        } catch (RateLimitExceededException ex) {
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", Long.toString(ex.retryAfterSeconds()));
            response.getWriter().write("{\"status\":429,\"error\":\"rate_limit_exceeded\","
                    + "\"message\":\"Too many requests. Please retry later.\"}");
            return false;
        } catch (Exception ex) {
            // Fail closed for AI endpoints: an unavailable limiter must not silently expose paid APIs.
            response.setStatus(HttpStatus.SERVICE_UNAVAILABLE.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setHeader("Retry-After", "30");
            response.getWriter().write("{\"status\":503,\"error\":\"rate_limiter_unavailable\","
                    + "\"message\":\"Request protection is temporarily unavailable. Please retry shortly.\"}");
            return false;
        }
    }

    private void enforce(String key, int limit, int windowSeconds, HttpServletResponse response) {
        String blockKey = key + ":blocked";
        Long blockedTtl = redis.getExpire(blockKey);
        if (blockedTtl != null && blockedTtl > 0) {
            throw new RateLimitExceededException(blockedTtl);
        }

        Long count = redis.opsForValue().increment(key);
        if (count == null) throw new IllegalStateException("Redis did not return a counter value.");
        if (count == 1L) redis.expire(key, Duration.ofSeconds(windowSeconds));

        if (count > limit) {
            redis.opsForValue().setIfAbsent(blockKey, "1", Duration.ofSeconds(properties.getBlockSeconds()));
            Long ttl = redis.getExpire(blockKey);
            throw new RateLimitExceededException(ttl == null || ttl < 1 ? properties.getBlockSeconds() : ttl);
        }

        Long ttl = redis.getExpire(key);
        response.setHeader("X-RateLimit-Limit", Integer.toString(limit));
        response.setHeader("X-RateLimit-Remaining", Long.toString(Math.max(0L, (long) limit - count)));
        if (ttl != null && ttl > 0) response.setHeader("X-RateLimit-Reset", Long.toString(ttl));
    }

    private String clientIp(HttpServletRequest request) {
        // Uses the address resolved by the servlet container. Configure forwarded-header
        // handling only behind a trusted reverse proxy that overwrites incoming forwarding headers.
        String address = request.getRemoteAddr();
        return address == null || address.isBlank() ? "unknown" : address;
    }

    private String digest(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash rate-limit key.", ex);
        }
    }

    private static final class RateLimitExceededException extends RuntimeException {
        private final long retryAfterSeconds;
        private RateLimitExceededException(long retryAfterSeconds) {
            this.retryAfterSeconds = Math.max(1, retryAfterSeconds);
        }
        private long retryAfterSeconds() { return retryAfterSeconds; }
    }
}
