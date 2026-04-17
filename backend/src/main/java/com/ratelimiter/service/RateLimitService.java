package com.ratelimiter.service;

import com.ratelimiter.entity.ApiKey;
import com.ratelimiter.entity.RateLimitPlan;
import com.ratelimiter.exception.ResourceNotFoundException;
import com.ratelimiter.repository.ApiKeyRepository;
import com.ratelimiter.service.ratelimit.RateLimitResult;
import com.ratelimiter.service.ratelimit.RateLimiter;
import com.ratelimiter.service.ratelimit.RateLimiterFactory;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class RateLimitService {

    private final ApiKeyRepository apiKeyRepository;
    private final RateLimiterFactory rateLimiterFactory;

    public RateLimitResult checkRateLimit(String apiKeyValue) {
        ApiKey apiKey = apiKeyRepository.findByKeyValue(apiKeyValue)
                .orElseThrow(() -> new ResourceNotFoundException("API key not found: " + apiKeyValue));

        if (apiKey.getStatus() != ApiKey.Status.ACTIVE) {
            return new RateLimitResult(false, 0, 0, 0);
        }

        RateLimitPlan plan = apiKey.getPlan();
        RateLimiter limiter = rateLimiterFactory.getLimiter(plan.getAlgorithm());

        // Check per-minute limit
        if (plan.getRequestsPerMinute() > 0) {
            RateLimitResult minuteResult = limiter.isAllowed(
                    apiKeyValue + ":min",
                    plan.getRequestsPerMinute(),
                    60
            );
            if (!minuteResult.isAllowed()) {
                log.warn("Rate limit exceeded (per-minute) for key: {}", apiKeyValue);
                return minuteResult;
            }
        }

        // Check per-hour limit
        if (plan.getRequestsPerHour() > 0) {
            RateLimitResult hourResult = limiter.isAllowed(
                    apiKeyValue + ":hr",
                    plan.getRequestsPerHour(),
                    3600
            );
            if (!hourResult.isAllowed()) {
                log.warn("Rate limit exceeded (per-hour) for key: {}", apiKeyValue);
                return hourResult;
            }
        }

        // Check per-day limit
        if (plan.getRequestsPerDay() > 0) {
            RateLimitResult dayResult = limiter.isAllowed(
                    apiKeyValue + ":day",
                    plan.getRequestsPerDay(),
                    86400
            );
            if (!dayResult.isAllowed()) {
                log.warn("Rate limit exceeded (per-day) for key: {}", apiKeyValue);
                return dayResult;
            }
        }

        // All checks passed - return the per-minute result for remaining count
        RateLimiter minuteLimiter = rateLimiterFactory.getLimiter(plan.getAlgorithm());
        return new RateLimitResult(true,
                plan.getRequestsPerMinute() > 0 ? plan.getRequestsPerMinute() : plan.getRequestsPerHour(),
                plan.getRequestsPerHour(),
                0);
    }

    public RateLimitResult testRateLimit(String algorithm, int maxRequests, int windowSeconds) {
        RateLimitPlan.Algorithm algo = RateLimitPlan.Algorithm.valueOf(algorithm.toUpperCase());
        RateLimiter limiter = rateLimiterFactory.getLimiter(algo);
        return limiter.isAllowed("test:" + algorithm, maxRequests, windowSeconds);
    }
}
