package com.ratelimiter.service;

import com.ratelimiter.dto.ApiKeyDto;
import com.ratelimiter.entity.ApiKey;
import com.ratelimiter.entity.RateLimitPlan;
import com.ratelimiter.exception.DuplicateResourceException;
import com.ratelimiter.exception.ResourceNotFoundException;
import com.ratelimiter.repository.ApiKeyRepository;
import com.ratelimiter.repository.RateLimitPlanRepository;
import com.ratelimiter.repository.RequestLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ApiKeyService {

    private final ApiKeyRepository apiKeyRepository;
    private final RateLimitPlanRepository planRepository;
    private final RequestLogRepository requestLogRepository;

    public ApiKeyDto.Response createApiKey(ApiKeyDto.CreateRequest request) {
        RateLimitPlan plan = planRepository.findById(request.getPlanId())
                .orElseThrow(() -> new ResourceNotFoundException("Plan not found with id: " + request.getPlanId()));

        String keyValue = generateUniqueKey();

        ApiKey apiKey = ApiKey.builder()
                .keyValue(keyValue)
                .name(request.getName())
                .description(request.getDescription())
                .plan(plan)
                .status(ApiKey.Status.ACTIVE)
                .ownerEmail(request.getOwnerEmail())
                .allowedEndpoints(request.getAllowedEndpoints() != null ?
                        String.join(",", request.getAllowedEndpoints()) : null)
                .expiresAt(request.getExpiresAt())
                .build();

        apiKey = apiKeyRepository.save(apiKey);
        log.info("Created API key: {} with plan: {}", apiKey.getName(), plan.getName());

        return mapToResponse(apiKey);
    }

    public List<ApiKeyDto.Response> getAllApiKeys() {
        return apiKeyRepository.findAll().stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    public ApiKeyDto.Response getApiKeyById(Long id) {
        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("API key not found with id: " + id));
        return mapToResponse(apiKey);
    }

    public ApiKeyDto.Response getApiKeyByValue(String keyValue) {
        ApiKey apiKey = apiKeyRepository.findByKeyValue(keyValue)
                .orElseThrow(() -> new ResourceNotFoundException("API key not found"));
        return mapToResponse(apiKey);
    }

    @Transactional
    public ApiKeyDto.Response updateApiKey(Long id, ApiKeyDto.UpdateRequest request) {
        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("API key not found with id: " + id));

        if (request.getName() != null) apiKey.setName(request.getName());
        if (request.getDescription() != null) apiKey.setDescription(request.getDescription());
        if (request.getExpiresAt() != null) apiKey.setExpiresAt(request.getExpiresAt());
        if (request.getAllowedEndpoints() != null) {
            apiKey.setAllowedEndpoints(String.join(",", request.getAllowedEndpoints()));
        }
        if (request.getPlanId() != null) {
            RateLimitPlan plan = planRepository.findById(request.getPlanId())
                    .orElseThrow(() -> new ResourceNotFoundException("Plan not found"));
            apiKey.setPlan(plan);
        }

        apiKey = apiKeyRepository.save(apiKey);
        return mapToResponse(apiKey);
    }

    @Transactional
    public ApiKeyDto.Response revokeApiKey(Long id) {
        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("API key not found with id: " + id));

        apiKey.setStatus(ApiKey.Status.REVOKED);
        apiKey.setRevokedAt(LocalDateTime.now());
        apiKey = apiKeyRepository.save(apiKey);

        log.info("Revoked API key: {}", apiKey.getName());
        return mapToResponse(apiKey);
    }

    @Transactional
    public ApiKeyDto.Response regenerateApiKey(Long id) {
        ApiKey apiKey = apiKeyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("API key not found with id: " + id));

        String newKey = generateUniqueKey();
        apiKey.setKeyValue(newKey);
        apiKey.setStatus(ApiKey.Status.ACTIVE);
        apiKey.setRevokedAt(null);
        apiKey = apiKeyRepository.save(apiKey);

        log.info("Regenerated API key for: {}", apiKey.getName());
        return mapToResponse(apiKey);
    }

    public void deleteApiKey(Long id) {
        if (!apiKeyRepository.existsById(id)) {
            throw new ResourceNotFoundException("API key not found with id: " + id);
        }
        apiKeyRepository.deleteById(id);
        log.info("Deleted API key with id: {}", id);
    }

    private String generateUniqueKey() {
        String key;
        do {
            key = "rl_" + UUID.randomUUID().toString().replace("-", "");
        } while (apiKeyRepository.existsByKeyValue(key));
        return key;
    }

    private ApiKeyDto.Response mapToResponse(ApiKey apiKey) {
        long usageToday = requestLogRepository.countRequestsSince(
                LocalDateTime.now().toLocalDate().atStartOfDay());

        int limitPerHour = apiKey.getPlan().getRequestsPerHour();
        double usagePct = limitPerHour > 0 ? (double) usageToday / (limitPerHour * 24) * 100 : 0;

        return ApiKeyDto.Response.builder()
                .id(apiKey.getId())
                .keyValue(apiKey.getKeyValue())
                .name(apiKey.getName())
                .description(apiKey.getDescription())
                .planName(apiKey.getPlan().getName())
                .planId(apiKey.getPlan().getId())
                .status(apiKey.getStatus().name())
                .ownerEmail(apiKey.getOwnerEmail())
                .allowedEndpoints(apiKey.getAllowedEndpoints() != null ?
                        Arrays.asList(apiKey.getAllowedEndpoints().split(",")) : null)
                .requestsPerHour(apiKey.getPlan().getRequestsPerHour())
                .usageToday(usageToday)
                .usagePercentage(Math.min(usagePct, 100.0))
                .expiresAt(apiKey.getExpiresAt())
                .createdAt(apiKey.getCreatedAt())
                .build();
    }
}
