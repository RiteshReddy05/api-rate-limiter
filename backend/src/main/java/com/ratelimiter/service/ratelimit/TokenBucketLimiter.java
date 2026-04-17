package com.ratelimiter.service.ratelimit;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class TokenBucketLimiter implements RateLimiter {

    private final StringRedisTemplate redisTemplate;

    // Lua script for atomic token bucket operation
    // KEYS[1] = bucket key (tokens remaining)
    // KEYS[2] = timestamp key (last refill time)
    // ARGV[1] = max tokens (bucket capacity)
    // ARGV[2] = refill rate (tokens per second)
    // ARGV[3] = current timestamp in milliseconds
    // Returns: {allowed (1/0), tokens_remaining, retry_after_ms}
    private static final String LUA_SCRIPT = """
            local tokens_key = KEYS[1]
            local timestamp_key = KEYS[2]
            local capacity = tonumber(ARGV[1])
            local refill_rate = tonumber(ARGV[2])
            local now = tonumber(ARGV[3])
            local ttl = math.ceil(capacity / refill_rate) * 2
            
            local last_tokens = tonumber(redis.call('get', tokens_key))
            local last_refreshed = tonumber(redis.call('get', timestamp_key))
            
            if last_tokens == nil then
                last_tokens = capacity
                last_refreshed = now
            end
            
            local elapsed = math.max(0, now - last_refreshed)
            local new_tokens = math.min(capacity, last_tokens + (elapsed * refill_rate / 1000))
            
            local allowed = 0
            local remaining = new_tokens
            local retry_after = 0
            
            if new_tokens >= 1 then
                new_tokens = new_tokens - 1
                allowed = 1
                remaining = new_tokens
            else
                retry_after = math.ceil((1 - new_tokens) / refill_rate * 1000)
            end
            
            redis.call('setex', tokens_key, ttl, tostring(new_tokens))
            redis.call('setex', timestamp_key, ttl, tostring(now))
            
            return {allowed, math.floor(remaining), retry_after}
            """;

    @Override
    public RateLimitResult isAllowed(String key, int maxRequests, int windowSeconds) {
        double refillRate = (double) maxRequests / windowSeconds;

        DefaultRedisScript<List> script = new DefaultRedisScript<>(LUA_SCRIPT, List.class);

        List<Long> result = redisTemplate.execute(
                script,
                List.of("rl:tb:tokens:" + key, "rl:tb:ts:" + key),
                String.valueOf(maxRequests),
                String.valueOf(refillRate),
                String.valueOf(System.currentTimeMillis())
        );

        if (result == null || result.size() < 3) {
            return new RateLimitResult(false, 0, maxRequests, 60);
        }

        boolean allowed = result.get(0) == 1L;
        int remaining = result.get(1).intValue();
        long retryAfter = result.get(2);

        return new RateLimitResult(allowed, remaining, maxRequests, retryAfter / 1000);
    }

    @Override
    public String getAlgorithmName() {
        return "TOKEN_BUCKET";
    }
}
