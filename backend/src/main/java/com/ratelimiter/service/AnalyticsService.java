package com.ratelimiter.service;

import com.ratelimiter.dto.AnalyticsDto;
import com.ratelimiter.entity.RequestLog;
import com.ratelimiter.repository.AlertLogRepository;
import com.ratelimiter.repository.ApiKeyRepository;
import com.ratelimiter.repository.RequestLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AnalyticsService {

    private final RequestLogRepository requestLogRepository;
    private final ApiKeyRepository apiKeyRepository;
    private final AlertLogRepository alertLogRepository;

    public AnalyticsDto.DashboardStats getDashboardStats() {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        LocalDateTime oneHourAgo = LocalDateTime.now().minusHours(1);

        long totalToday = requestLogRepository.countRequestsSince(startOfDay);
        long totalHour = requestLogRepository.countRequestsSince(oneHourAgo);
        long activeKeys = apiKeyRepository.countActiveKeys();
        long errorsToday = requestLogRepository.countErrorsSince(startOfDay);
        Double avgResponseTime = requestLogRepository.avgResponseTimeSince(startOfDay);
        long unresolvedAlerts = alertLogRepository.countByResolvedFalse();

        long blockedToday = 0;
        try {
            List<Object[]> statusCodes = requestLogRepository.countByStatusCodeSince(startOfDay);
            for (Object[] row : statusCodes) {
                int code = ((Number) row[0]).intValue();
                if (code == 429 || code == 403) {
                    blockedToday += ((Number) row[1]).longValue();
                }
            }
        } catch (Exception e) {
            log.warn("Error counting blocked requests", e);
        }

        double errorRate = totalToday > 0 ? (double) errorsToday / totalToday * 100 : 0;

        return AnalyticsDto.DashboardStats.builder()
                .totalRequestsToday(totalToday)
                .totalRequestsHour(totalHour)
                .activeApiKeys(activeKeys)
                .errorRate(Math.round(errorRate * 100.0) / 100.0)
                .avgResponseTimeMs(avgResponseTime != null ? Math.round(avgResponseTime * 100.0) / 100.0 : 0)
                .blockedRequests(blockedToday)
                .unresolvedAlerts(unresolvedAlerts)
                .build();
    }

    public List<AnalyticsDto.TopConsumer> getTopConsumers(int limit) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        Pageable pageable = PageRequest.of(0, limit);
        List<Object[]> results = requestLogRepository.findTopConsumersSince(startOfDay, pageable);

        return results.stream()
                .map(row -> AnalyticsDto.TopConsumer.builder()
                        .apiKeyValue(row[0] != null ? row[0].toString() : "unknown")
                        .requestCount(((Number) row[1]).longValue())
                        .build())
                .collect(Collectors.toList());
    }

    public List<AnalyticsDto.TopIp> getTopIps(int limit) {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        Pageable pageable = PageRequest.of(0, limit);
        List<Object[]> results = requestLogRepository.findTopIpsSince(startOfDay, pageable);

        return results.stream()
                .map(row -> AnalyticsDto.TopIp.builder()
                        .ipAddress(row[0].toString())
                        .requestCount(((Number) row[1]).longValue())
                        .build())
                .collect(Collectors.toList());
    }

    public List<AnalyticsDto.StatusCodeBreakdown> getStatusCodeBreakdown() {
        LocalDateTime startOfDay = LocalDate.now().atStartOfDay();
        List<Object[]> results = requestLogRepository.countByStatusCodeSince(startOfDay);

        return results.stream()
                .map(row -> AnalyticsDto.StatusCodeBreakdown.builder()
                        .statusCode(((Number) row[0]).intValue())
                        .count(((Number) row[1]).longValue())
                        .build())
                .collect(Collectors.toList());
    }

    public AnalyticsDto.FullAnalytics getFullAnalytics() {
        return AnalyticsDto.FullAnalytics.builder()
                .dashboard(getDashboardStats())
                .topConsumers(getTopConsumers(10))
                .topIps(getTopIps(10))
                .statusCodes(getStatusCodeBreakdown())
                .build();
    }

    public Page<RequestLog> searchLogs(String apiKeyValue, String ipAddress,
                                        Integer statusCode, String startDate, String endDate,
                                        int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp"));

        LocalDateTime start = startDate != null ?
                LocalDate.parse(startDate, DateTimeFormatter.ISO_DATE).atStartOfDay() :
                LocalDate.now().atStartOfDay();
        LocalDateTime end = endDate != null ?
                LocalDate.parse(endDate, DateTimeFormatter.ISO_DATE).atTime(23, 59, 59) :
                LocalDateTime.now();

        if (apiKeyValue != null && !apiKeyValue.isEmpty()) {
            return requestLogRepository.findByApiKeyValueAndTimestampBetween(apiKeyValue, start, end, pageable);
        }
        if (ipAddress != null && !ipAddress.isEmpty()) {
            return requestLogRepository.findByIpAddressAndTimestampBetween(ipAddress, start, end, pageable);
        }

        return requestLogRepository.findByTimestampBetween(start, end, pageable);
    }
}
