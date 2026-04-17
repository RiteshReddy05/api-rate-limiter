package com.ratelimiter.controller;

import com.ratelimiter.dto.ApiKeyDto;
import com.ratelimiter.dto.ApiResponse;
import com.ratelimiter.service.ApiKeyService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/keys")
@RequiredArgsConstructor
public class ApiKeyController {

    private final ApiKeyService apiKeyService;

    @PostMapping
    public ResponseEntity<ApiResponse<ApiKeyDto.Response>> createKey(@Valid @RequestBody ApiKeyDto.CreateRequest request) {
        ApiKeyDto.Response response = apiKeyService.createApiKey(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("API key created successfully", response));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ApiKeyDto.Response>>> getAllKeys() {
        List<ApiKeyDto.Response> keys = apiKeyService.getAllApiKeys();
        return ResponseEntity.ok(ApiResponse.ok(keys));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<ApiKeyDto.Response>> getKeyById(@PathVariable Long id) {
        ApiKeyDto.Response response = apiKeyService.getApiKeyById(id);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<ApiKeyDto.Response>> updateKey(
            @PathVariable Long id, @RequestBody ApiKeyDto.UpdateRequest request) {
        ApiKeyDto.Response response = apiKeyService.updateApiKey(id, request);
        return ResponseEntity.ok(ApiResponse.ok("API key updated", response));
    }

    @PostMapping("/{id}/revoke")
    public ResponseEntity<ApiResponse<ApiKeyDto.Response>> revokeKey(@PathVariable Long id) {
        ApiKeyDto.Response response = apiKeyService.revokeApiKey(id);
        return ResponseEntity.ok(ApiResponse.ok("API key revoked", response));
    }

    @PostMapping("/{id}/regenerate")
    public ResponseEntity<ApiResponse<ApiKeyDto.Response>> regenerateKey(@PathVariable Long id) {
        ApiKeyDto.Response response = apiKeyService.regenerateApiKey(id);
        return ResponseEntity.ok(ApiResponse.ok("API key regenerated", response));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteKey(@PathVariable Long id) {
        apiKeyService.deleteApiKey(id);
        return ResponseEntity.ok(ApiResponse.ok("API key deleted", null));
    }
}
