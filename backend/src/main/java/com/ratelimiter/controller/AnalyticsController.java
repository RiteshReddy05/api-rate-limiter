package com.ratelimiter.controller;

import com.ratelimiter.dto.AnalyticsDto;
import com.ratelimiter.dto.ApiResponse;
import com.ratelimiter.entity.RequestLog;
import com.ratelimiter.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/dashboard")
    public ResponseEntity<ApiResponse<AnalyticsDto.DashboardStats>> getDashboard() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getDashboardStats()));
    }

    @GetMapping("/full")
    public ResponseEntity<ApiResponse<AnalyticsDto.FullAnalytics>> getFullAnalytics() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getFullAnalytics()));
    }

    @GetMapping("/top-consumers")
    public ResponseEntity<ApiResponse<List<AnalyticsDto.TopConsumer>>> getTopConsumers(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getTopConsumers(limit)));
    }

    @GetMapping("/top-ips")
    public ResponseEntity<ApiResponse<List<AnalyticsDto.TopIp>>> getTopIps(
            @RequestParam(defaultValue = "10") int limit) {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getTopIps(limit)));
    }

    @GetMapping("/status-codes")
    public ResponseEntity<ApiResponse<List<AnalyticsDto.StatusCodeBreakdown>>> getStatusCodes() {
        return ResponseEntity.ok(ApiResponse.ok(analyticsService.getStatusCodeBreakdown()));
    }

    @GetMapping("/logs")
    public ResponseEntity<ApiResponse<Page<RequestLog>>> searchLogs(
            @RequestParam(required = false) String apiKeyValue,
            @RequestParam(required = false) String ipAddress,
            @RequestParam(required = false) Integer statusCode,
            @RequestParam(required = false) String startDate,
            @RequestParam(required = false) String endDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        Page<RequestLog> logs = analyticsService.searchLogs(
                apiKeyValue, ipAddress, statusCode, startDate, endDate, page, size);
        return ResponseEntity.ok(ApiResponse.ok(logs));
    }
}
