package com.ratelimiter.controller;

import com.ratelimiter.dto.ApiResponse;
import com.ratelimiter.entity.AlertLog;
import com.ratelimiter.service.AlertService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alerts")
@RequiredArgsConstructor
public class AlertController {

    private final AlertService alertService;

    @GetMapping
    public ResponseEntity<ApiResponse<Page<AlertLog>>> getAlerts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(alertService.getAlerts(page, size)));
    }

    @GetMapping("/unresolved")
    public ResponseEntity<ApiResponse<Page<AlertLog>>> getUnresolvedAlerts(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(ApiResponse.ok(alertService.getUnresolvedAlerts(page, size)));
    }

    @PostMapping("/{id}/resolve")
    public ResponseEntity<ApiResponse<String>> resolveAlert(@PathVariable Long id) {
        alertService.resolveAlert(id);
        return ResponseEntity.ok(ApiResponse.ok("Alert resolved", null));
    }
}
