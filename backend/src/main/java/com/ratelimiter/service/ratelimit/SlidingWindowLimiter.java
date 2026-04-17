package com.ratelimiter.service.ratelimit;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class SlidingWindowLimiter implements RateLimiter {

    private final StringRedisTemplate redisTemplate;

    // Lua script for sliding window using sorted sets
    // Each request is stored as a member with score = timestamp
    // We count members within the window and decide allow/reject
    private static final String LUA_SCRIPT = """
            local key = KEYS[1]
            local max_requests = tonumber(ARGV[1])
            local window_ms = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            local member = ARGV[4]
            local window_start = now - window_ms
            
            redis.call('zremrangebyscore', key, '-inf', window_start)
            
            local current_count = redis.call('zcard', key)
            
            if current_count < max_requests then
                redis.call('zadd', key, now, member)
                redis.call('pexpire', key, window_ms * 2)
                local remaining = max_requests - current_count - 1
                return {1, remaining, 0}
            else
                local oldest = redis.call('zrange', key, 0, 0, 'WITHSCORES')
                local retry_after = 0
                if #oldest >= 2 then
                    retry_after = tonumber(oldest[2]) + window_ms - now
                    if retry_after < 0 then retry_after = 0 end
                end
                return {0, 0, retry_after}
            end
            """;

    @Override
    public RateLimitResult isAllowed(String key, int maxRequests, int windowSeconds) {
        long windowMs = (long) windowSeconds * 1000;
        long now = System.currentTimeMillis();
        String member = now + ":" + Math.random();

        DefaultRedisScript<List> script = new DefaultRedisScript<>(LUA_SCRIPT, List.class);

        List<Long> result = redisTemplate.execute(
                script,
                List.of("rl:sw:" + key),
                String.valueOf(maxRequests),
                String.valueOf(windowMs),
                String.valueOf(now),
                member
        );

        if (result == null || result.size() < 3) {
            return new RateLimitResult(false, 0, maxRequests, 60);
        }

        boolean allowed = result.get(0) == 1L;
        int remaining = result.get(1).intValue();
        long retryAfterMs = result.get(2);

        return new RateLimitResult(allowed, remaining, maxRequests, retryAfterMs / 1000);
    }

    @Override
    public String getAlgorithmName() {
        return "SLIDING_WINDOW";
    }
}
