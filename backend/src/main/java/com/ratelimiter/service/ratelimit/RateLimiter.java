package com.ratelimiter.service.ratelimit;

public interface RateLimiter {
    RateLimitResult isAllowed(String key, int maxRequests, int windowSeconds);
    String getAlgorithmName();
}
