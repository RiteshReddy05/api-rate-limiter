package com.ratelimiter.controller;

import com.ratelimiter.dto.ApiResponse;
import com.ratelimiter.entity.RateLimitPlan;
import com.ratelimiter.repository.RateLimitPlanRepository;
import com.ratelimiter.service.RateLimitService;
import com.ratelimiter.service.ratelimit.RateLimitResult;
import com.ratelimiter.service.ratelimit.RateLimiterFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ratelimit")
@RequiredArgsConstructor
public class RateLimitController {

    private final RateLimitService rateLimitService;
    private final RateLimiterFactory rateLimiterFactory;
    private final RateLimitPlanRepository planRepository;

    @GetMapping("/test")
    public ResponseEntity<ApiResponse<Map<String, Object>>> testRateLimit(
            @RequestParam(defaultValue = "SLIDING_WINDOW") String algorithm,
            @RequestParam(defaultValue = "5") int maxRequests,
            @RequestParam(defaultValue = "60") int windowSeconds) {

        RateLimitResult result = rateLimitService.testRateLimit(algorithm, maxRequests, windowSeconds);

        Map<String, Object> data = Map.of(
                "allowed", result.isAllowed(),
                "remaining", result.getRemaining(),
                "limit", result.getLimit(),
                "retryAfterSeconds", result.getRetryAfterSeconds(),
                "algorithm", algorithm
        );

        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    @GetMapping("/check/{apiKeyValue}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> checkKey(@PathVariable String apiKeyValue) {
        RateLimitResult result = rateLimitService.checkRateLimit(apiKeyValue);

        Map<String, Object> data = Map.of(
                "allowed", result.isAllowed(),
                "remaining", result.getRemaining(),
                "limit", result.getLimit(),
                "retryAfterSeconds", result.getRetryAfterSeconds()
        );

        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    @GetMapping("/algorithms")
    public ResponseEntity<ApiResponse<Map<String, String>>> getAlgorithms() {
        return ResponseEntity.ok(ApiResponse.ok(rateLimiterFactory.getAlgorithmDescriptions()));
    }

    @GetMapping("/plans")
    public ResponseEntity<ApiResponse<List<RateLimitPlan>>> getPlans() {
        return ResponseEntity.ok(ApiResponse.ok(planRepository.findByIsActiveTrue()));
    }
}
