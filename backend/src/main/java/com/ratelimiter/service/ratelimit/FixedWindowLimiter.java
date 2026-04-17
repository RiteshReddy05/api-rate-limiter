package com.ratelimiter.service.ratelimit;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class FixedWindowLimiter implements RateLimiter {

    private final StringRedisTemplate redisTemplate;

    // Lua script for fixed window counter
    // Key includes the current window identifier (e.g., current minute)
    // Simple INCR + EXPIRE pattern but done atomically
    private static final String LUA_SCRIPT = """
            local key = KEYS[1]
            local max_requests = tonumber(ARGV[1])
            local window_seconds = tonumber(ARGV[2])
            
            local current = redis.call('incr', key)
            
            if current == 1 then
                redis.call('expire', key, window_seconds)
            end
            
            if current <= max_requests then
                local remaining = max_requests - current
                return {1, remaining, 0}
            else
                local ttl = redis.call('ttl', key)
                if ttl < 0 then ttl = window_seconds end
                redis.call('decr', key)
                return {0, 0, ttl}
            end
            """;

    @Override
    public RateLimitResult isAllowed(String key, int maxRequests, int windowSeconds) {
        long windowId = System.currentTimeMillis() / (windowSeconds * 1000L);
        String windowKey = "rl:fw:" + key + ":" + windowId;

        DefaultRedisScript<List> script = new DefaultRedisScript<>(LUA_SCRIPT, List.class);

        List<Long> result = redisTemplate.execute(
                script,
                List.of(windowKey),
                String.valueOf(maxRequests),
                String.valueOf(windowSeconds)
        );

        if (result == null || result.size() < 3) {
            return new RateLimitResult(false, 0, maxRequests, 60);
        }

        boolean allowed = result.get(0) == 1L;
        int remaining = result.get(1).intValue();
        long retryAfter = result.get(2);

        return new RateLimitResult(allowed, remaining, maxRequests, retryAfter);
    }

    @Override
    public String getAlgorithmName() {
        return "FIXED_WINDOW";
    }
}
