package com.ratelimiter.dto;

import lombok.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public class AnalyticsDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DashboardStats {
        private long totalRequestsToday;
        private long totalRequestsHour;
        private long activeApiKeys;
        private double errorRate;
        private double avgResponseTimeMs;
        private long blockedRequests;
        private long unresolvedAlerts;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TimeSeriesPoint {
        private String time;
        private long count;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TopConsumer {
        private String apiKeyValue;
        private long requestCount;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TopIp {
        private String ipAddress;
        private long requestCount;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class StatusCodeBreakdown {
        private int statusCode;
        private long count;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class FullAnalytics {
        private DashboardStats dashboard;
        private List<TopConsumer> topConsumers;
        private List<TopIp> topIps;
        private List<StatusCodeBreakdown> statusCodes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class LogSearchRequest {
        private String apiKeyValue;
        private String ipAddress;
        private Integer statusCode;
        private String startDate;
        private String endDate;
        private int page;
        private int size;
    }
}
