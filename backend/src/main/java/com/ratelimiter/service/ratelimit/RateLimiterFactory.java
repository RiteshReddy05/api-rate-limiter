package com.ratelimiter.service.ratelimit;

import com.ratelimiter.entity.RateLimitPlan;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
@RequiredArgsConstructor
public class RateLimiterFactory {

    private final TokenBucketLimiter tokenBucketLimiter;
    private final SlidingWindowLimiter slidingWindowLimiter;
    private final FixedWindowLimiter fixedWindowLimiter;

    public RateLimiter getLimiter(RateLimitPlan.Algorithm algorithm) {
        return switch (algorithm) {
            case TOKEN_BUCKET -> tokenBucketLimiter;
            case SLIDING_WINDOW -> slidingWindowLimiter;
            case FIXED_WINDOW -> fixedWindowLimiter;
        };
    }

    public Map<String, String> getAlgorithmDescriptions() {
        return Map.of(
                "TOKEN_BUCKET", "Smooth rate limiting with burst support. Tokens refill continuously. Best for APIs needing burst tolerance.",
                "SLIDING_WINDOW", "Precise counting over a rolling time window using sorted sets. Most accurate, slightly more memory.",
                "FIXED_WINDOW", "Simple counter that resets at window boundaries. Lightweight but allows burst at window edges."
        );
    }
}
