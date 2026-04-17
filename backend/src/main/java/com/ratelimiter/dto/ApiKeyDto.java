package com.ratelimiter.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.time.LocalDateTime;
import java.util.List;

public class ApiKeyDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "Name is required")
        private String name;
        private String description;
        @NotNull(message = "Plan ID is required")
        private Long planId;
        private String ownerEmail;
        private List<String> allowedEndpoints;
        private LocalDateTime expiresAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private String keyValue;
        private String name;
        private String description;
        private String planName;
        private Long planId;
        private String status;
        private String ownerEmail;
        private List<String> allowedEndpoints;
        private int requestsPerHour;
        private long usageToday;
        private double usagePercentage;
        private LocalDateTime expiresAt;
        private LocalDateTime createdAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class UpdateRequest {
        private String name;
        private String description;
        private Long planId;
        private List<String> allowedEndpoints;
        private LocalDateTime expiresAt;
    }
}
