package com.ratelimiter.service;

import com.ratelimiter.entity.ApiKey;
import com.ratelimiter.entity.RequestLog;
import com.ratelimiter.exception.ResourceNotFoundException;
import com.ratelimiter.repository.ApiKeyRepository;
import com.ratelimiter.repository.RequestLogRepository;
import com.ratelimiter.service.ratelimit.RateLimitResult;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Enumeration;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class GatewayService {

    private final ApiKeyRepository apiKeyRepository;
    private final RequestLogRepository requestLogRepository;
    private final RateLimitService rateLimitService;
    private final IpRuleService ipRuleService;
    private final RequestLogService requestLogService;
    private final RestTemplate restTemplate;

    @Value("${app.gateway.target-base-url}")
    private String targetBaseUrl;

    // Auto-blacklist threshold: if IP exceeds limit 5 times within 10 min, auto-blacklist
    private static final int ABUSE_THRESHOLD = 100;
    private static final int ABUSE_WINDOW_MINUTES = 10;

    public ResponseEntity<String> processRequest(HttpServletRequest request, String path, String body) {
        long startTime = System.currentTimeMillis();
        String clientIp = extractClientIp(request);
        String apiKey = request.getHeader("X-API-Key");
        String method = request.getMethod();
        String endpoint = "/" + path;

        // 1. Check IP blacklist
        if (ipRuleService.isBlacklisted(clientIp)) {
            long elapsed = System.currentTimeMillis() - startTime;
            logRequest(null, null, clientIp, endpoint, method, 403, elapsed,
                    request.getHeader("User-Agent"), "IP blacklisted");
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"Your IP is blacklisted\"}");
        }

        // 2. Check IP whitelist - bypass rate limiting if whitelisted
        boolean isWhitelisted = ipRuleService.isWhitelisted(clientIp);

        // 3. Validate API key
        if (apiKey == null || apiKey.isEmpty()) {
            long elapsed = System.currentTimeMillis() - startTime;
            logRequest(null, null, clientIp, endpoint, method, 401, elapsed,
                    request.getHeader("User-Agent"), "Missing API key");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("{\"error\":\"Missing X-API-Key header\"}");
        }

        ApiKey keyEntity;
        try {
            keyEntity = apiKeyRepository.findByKeyValue(apiKey)
                    .orElseThrow(() -> new ResourceNotFoundException("Invalid API key"));
        } catch (ResourceNotFoundException e) {
            long elapsed = System.currentTimeMillis() - startTime;
            logRequest(null, apiKey, clientIp, endpoint, method, 401, elapsed,
                    request.getHeader("User-Agent"), "Invalid API key");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body("{\"error\":\"Invalid API key\"}");
        }

        // 4. Check key status
        if (keyEntity.getStatus() != ApiKey.Status.ACTIVE) {
            long elapsed = System.currentTimeMillis() - startTime;
            logRequest(keyEntity.getId(), apiKey, clientIp, endpoint, method, 403, elapsed,
                    request.getHeader("User-Agent"), "API key " + keyEntity.getStatus());
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"API key is " + keyEntity.getStatus() + "\"}");
        }

        // 5. Check key expiry
        if (keyEntity.getExpiresAt() != null && keyEntity.getExpiresAt().isBefore(LocalDateTime.now())) {
            long elapsed = System.currentTimeMillis() - startTime;
            logRequest(keyEntity.getId(), apiKey, clientIp, endpoint, method, 403, elapsed,
                    request.getHeader("User-Agent"), "API key expired");
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body("{\"error\":\"API key has expired\"}");
        }

        // 6. Check endpoint scope
        if (keyEntity.getAllowedEndpoints() != null && !keyEntity.getAllowedEndpoints().isEmpty()) {
            boolean allowed = false;
            for (String allowedEndpoint : keyEntity.getAllowedEndpoints().split(",")) {
                if (endpoint.startsWith(allowedEndpoint.trim())) {
                    allowed = true;
                    break;
                }
            }
            if (!allowed) {
                long elapsed = System.currentTimeMillis() - startTime;
                logRequest(keyEntity.getId(), apiKey, clientIp, endpoint, method, 403, elapsed,
                        request.getHeader("User-Agent"), "Endpoint not allowed for this key");
                return ResponseEntity.status(HttpStatus.FORBIDDEN)
                        .body("{\"error\":\"This API key does not have access to this endpoint\"}");
            }
        }

        // 7. Rate limit check (skip if whitelisted)
        RateLimitResult rateLimitResult = null;
        if (!isWhitelisted) {
            rateLimitResult = rateLimitService.checkRateLimit(apiKey);
            if (!rateLimitResult.isAllowed()) {
                // Check abuse pattern
                checkAndAutoBlacklist(clientIp);

                long elapsed = System.currentTimeMillis() - startTime;
                logRequest(keyEntity.getId(), apiKey, clientIp, endpoint, method, 429, elapsed,
                        request.getHeader("User-Agent"), "Rate limit exceeded");

                HttpHeaders headers = new HttpHeaders();
                headers.add("X-RateLimit-Limit", String.valueOf(rateLimitResult.getLimit()));
                headers.add("X-RateLimit-Remaining", "0");
                headers.add("Retry-After", String.valueOf(rateLimitResult.getRetryAfterSeconds()));

                return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                        .headers(headers)
                        .body("{\"error\":\"Rate limit exceeded\",\"retryAfter\":" +
                                rateLimitResult.getRetryAfterSeconds() + "}");
            }
        }

        // 8. Forward request to backend
        try {
            ResponseEntity<String> backendResponse = forwardRequest(request, path, body, method);

            long elapsed = System.currentTimeMillis() - startTime;
            logRequest(keyEntity.getId(), apiKey, clientIp, endpoint, method,
                    backendResponse.getStatusCode().value(), elapsed,
                    request.getHeader("User-Agent"), null);

            // Add rate limit headers to response
            HttpHeaders responseHeaders = new HttpHeaders();
            responseHeaders.putAll(backendResponse.getHeaders());
            if (rateLimitResult != null) {
                responseHeaders.set("X-RateLimit-Limit", String.valueOf(rateLimitResult.getLimit()));
                responseHeaders.set("X-RateLimit-Remaining", String.valueOf(rateLimitResult.getRemaining()));
            }

            return ResponseEntity.status(backendResponse.getStatusCode())
                    .headers(responseHeaders)
                    .body(backendResponse.getBody());

        } catch (HttpStatusCodeException e) {
            long elapsed = System.currentTimeMillis() - startTime;
            logRequest(keyEntity.getId(), apiKey, clientIp, endpoint, method,
                    e.getStatusCode().value(), elapsed, request.getHeader("User-Agent"),
                    "Backend error: " + e.getStatusCode());
            return ResponseEntity.status(e.getStatusCode())
                    .body(e.getResponseBodyAsString());
        } catch (Exception e) {
            log.error("Gateway forward error", e);
            long elapsed = System.currentTimeMillis() - startTime;
            logRequest(keyEntity.getId(), apiKey, clientIp, endpoint, method, 502, elapsed,
                    request.getHeader("User-Agent"), "Bad gateway");
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body("{\"error\":\"Backend service unavailable\"}");
        }
    }

    private ResponseEntity<String> forwardRequest(HttpServletRequest request, String path, String body, String method) {
        String targetUrl = targetBaseUrl + "/" + path;
        if (request.getQueryString() != null) {
            targetUrl += "?" + request.getQueryString();
        }

        HttpHeaders headers = new HttpHeaders();
        Enumeration<String> headerNames = request.getHeaderNames();
        while (headerNames.hasMoreElements()) {
            String name = headerNames.nextElement();
            // Skip hop-by-hop headers and our custom headers
            if (!name.equalsIgnoreCase("host") &&
                !name.equalsIgnoreCase("x-api-key") &&
                !name.equalsIgnoreCase("authorization") &&
                !name.equalsIgnoreCase("content-length")) {
                headers.put(name, Collections.list(request.getHeaders(name)));
            }
        }
        headers.set("X-Forwarded-For", request.getRemoteAddr());
        headers.set("X-Forwarded-By", "api-rate-limiter-gateway");

        HttpEntity<String> entity = new HttpEntity<>(body, headers);
        HttpMethod httpMethod = HttpMethod.valueOf(method);

        return restTemplate.exchange(targetUrl, httpMethod, entity, String.class);
    }

    private void checkAndAutoBlacklist(String ipAddress) {
        LocalDateTime since = LocalDateTime.now().minusMinutes(ABUSE_WINDOW_MINUTES);
        long blockedCount = requestLogRepository.countBlockedByIpSince(ipAddress, since);

        if (blockedCount >= ABUSE_THRESHOLD) {
            ipRuleService.autoBlacklist(ipAddress,
                    "Auto-blocked: exceeded rate limit " + blockedCount + " times in " +
                            ABUSE_WINDOW_MINUTES + " minutes");
        }
    }

    private void logRequest(Long apiKeyId, String apiKeyValue, String ip, String endpoint,
                             String method, int statusCode, long elapsed, String userAgent, String blockedReason) {
        RequestLog logEntry = RequestLog.builder()
                .apiKeyId(apiKeyId)
                .apiKeyValue(apiKeyValue)
                .ipAddress(ip)
                .endpoint(endpoint)
                .method(method)
                .statusCode(statusCode)
                .responseTimeMs(elapsed)
                .userAgent(userAgent)
                .blockedReason(blockedReason)
                .timestamp(LocalDateTime.now())
                .build();
        requestLogService.logRequest(logEntry);
    }

    private String extractClientIp(HttpServletRequest request) {
        String xForwardedFor = request.getHeader("X-Forwarded-For");
        if (xForwardedFor != null && !xForwardedFor.isEmpty()) {
            return xForwardedFor.split(",")[0].trim();
        }
        String xRealIp = request.getHeader("X-Real-IP");
        if (xRealIp != null && !xRealIp.isEmpty()) {
            return xRealIp;
        }
        return request.getRemoteAddr();
    }
}
