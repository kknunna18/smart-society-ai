package com.example.smartsocietyai.security.ratelimit;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RedisRateLimitInterceptorTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void disabledLimiterAllowsRequestWithoutCallingRedis() throws Exception {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        RateLimitProperties properties = new RateLimitProperties();
        properties.setEnabled(false);
        RedisRateLimitInterceptor interceptor = new RedisRateLimitInterceptor(redis, properties);

        MockHttpServletResponse response = new MockHttpServletResponse();
        assertTrue(interceptor.preHandle(request("/api/ai/chat"), response, new Object()));
        verifyNoInteractions(redis);
    }

    @Test
    void allowsRequestAndPublishesRateLimitHeaders() throws Exception {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(redis.getExpire(anyString())).thenReturn(-2L, 60L);
        when(values.increment(anyString())).thenReturn(1L);
        when(redis.expire(anyString(), any(Duration.class))).thenReturn(true);

        RateLimitProperties properties = new RateLimitProperties();
        properties.setIpRequests(5);
        RedisRateLimitInterceptor interceptor = new RedisRateLimitInterceptor(redis, properties);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request("/api/ai/chat"), response, new Object()));
        assertEquals("5", response.getHeader("X-RateLimit-Limit"));
        assertEquals("4", response.getHeader("X-RateLimit-Remaining"));
        assertEquals("60", response.getHeader("X-RateLimit-Reset"));
    }

    @Test
    void blocksRequestWhenLimitIsExceededAndReturnsRetryAfter() throws Exception {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(redis.getExpire(anyString())).thenReturn(-2L, 120L);
        when(values.increment(anyString())).thenReturn(2L);
        when(values.setIfAbsent(anyString(), eq("1"), any(Duration.class))).thenReturn(true);

        RateLimitProperties properties = new RateLimitProperties();
        properties.setIpRequests(1);
        properties.setBlockSeconds(120);
        RedisRateLimitInterceptor interceptor = new RedisRateLimitInterceptor(redis, properties);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request("/api/ai/chat"), response, new Object()));
        assertEquals(429, response.getStatus());
        assertEquals("120", response.getHeader("Retry-After"));
        assertTrue(response.getContentAsString().contains("rate_limit_exceeded"));
    }

    @Test
    void failsClosedWhenRedisIsUnavailable() throws Exception {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        when(redis.getExpire(anyString())).thenThrow(new IllegalStateException("Redis unavailable"));
        RedisRateLimitInterceptor interceptor =
                new RedisRateLimitInterceptor(redis, new RateLimitProperties());
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request("/api/ai/chat"), response, new Object()));
        assertEquals(503, response.getStatus());
        assertEquals("30", response.getHeader("Retry-After"));
        assertTrue(response.getContentAsString().contains("rate_limiter_unavailable"));
    }

    @Test
    void appliesAuthenticatedPrincipalLimitAfterIpLimit() throws Exception {
        StringRedisTemplate redis = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(values);
        when(redis.getExpire(anyString())).thenReturn(-2L, 60L, -2L, 60L);
        when(values.increment(anyString())).thenReturn(1L, 1L);
        when(redis.expire(anyString(), any(Duration.class))).thenReturn(true);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("resident-42", "n/a"));
        RateLimitProperties properties = new RateLimitProperties();
        RedisRateLimitInterceptor interceptor = new RedisRateLimitInterceptor(redis, properties);
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertTrue(interceptor.preHandle(request("/api/ai/chat"), response, new Object()));
        verify(values, times(2)).increment(anyString());
    }

    private HttpServletRequest request(String path) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI(path);
        request.setRemoteAddr("192.0.2.10");
        return request;
    }
}
