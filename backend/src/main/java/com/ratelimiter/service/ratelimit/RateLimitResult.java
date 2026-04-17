package com.ratelimiter.service.ratelimit;

import lombok.*;

@Getter
@AllArgsConstructor
public class RateLimitResult {
    private final boolean allowed;
    private final int remaining;
    private final int limit;
    private final long retryAfterSeconds;
}
