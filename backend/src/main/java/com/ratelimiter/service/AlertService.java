package com.ratelimiter.service;

import com.ratelimiter.entity.AlertLog;
import com.ratelimiter.repository.AlertLogRepository;
import com.ratelimiter.repository.RequestLogRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AlertService {

    private final AlertLogRepository alertLogRepository;
    private final RequestLogRepository requestLogRepository;

    // Run every 5 minutes — check for high error rates
    @Scheduled(fixedRate = 300000)
    public void checkErrorRate() {
        LocalDateTime fiveMinAgo = LocalDateTime.now().minusMinutes(5);
        long totalRequests = requestLogRepository.countRequestsSince(fiveMinAgo);
        long errorRequests = requestLogRepository.countErrorsSince(fiveMinAgo);

        if (totalRequests > 10) {
            double errorRate = (double) errorRequests / totalRequests * 100;
            if (errorRate > 10) {
                createAlert(
                        AlertLog.AlertType.HIGH_ERROR_RATE,
                        AlertLog.Severity.WARNING,
                        String.format("High error rate detected: %.1f%% (%d errors out of %d requests in last 5 minutes)",
                                errorRate, errorRequests, totalRequests),
                        null, null
                );
            }
        }
    }

    // Run every minute — check for DDoS-like traffic
    @Scheduled(fixedRate = 60000)
    public void checkDdosPatterns() {
        LocalDateTime oneMinAgo = LocalDateTime.now().minusMinutes(1);

        try {
            var topIps = requestLogRepository.findTopIpsSince(oneMinAgo, PageRequest.of(0, 5));
            for (Object[] row : topIps) {
                String ip = row[0].toString();
                long count = ((Number) row[1]).longValue();

                if (count >= 500) {
                    createAlert(
                            AlertLog.AlertType.SUSPECTED_DDOS,
                            AlertLog.Severity.CRITICAL,
                            String.format("Suspected DDoS: IP %s sent %d requests in last minute", ip, count),
                            null, ip
                    );
                }
            }
        } catch (Exception e) {
            log.debug("DDoS check skipped — no data yet");
        }
    }

    public void createRateLimitWarning(String apiKeyValue, double usagePercentage) {
        createAlert(
                AlertLog.AlertType.RATE_LIMIT_WARNING,
                AlertLog.Severity.INFO,
                String.format("API key %s has reached %.0f%% of rate limit", apiKeyValue, usagePercentage),
                apiKeyValue, null
        );
    }

    public void createAlert(AlertLog.AlertType type, AlertLog.Severity severity,
                             String message, String apiKeyValue, String ipAddress) {
        AlertLog alert = AlertLog.builder()
                .alertType(type)
                .severity(severity)
                .message(message)
                .apiKeyValue(apiKeyValue)
                .ipAddress(ipAddress)
                .resolved(false)
                .build();

        alertLogRepository.save(alert);
        log.warn("ALERT [{}] [{}]: {}", severity, type, message);
    }

    public Page<AlertLog> getAlerts(int page, int size) {
        return alertLogRepository.findAll(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    public Page<AlertLog> getUnresolvedAlerts(int page, int size) {
        return alertLogRepository.findByResolvedFalse(
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    public void resolveAlert(Long id) {
        AlertLog alert = alertLogRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Alert not found"));
        alert.setResolved(true);
        alertLogRepository.save(alert);
    }
}
