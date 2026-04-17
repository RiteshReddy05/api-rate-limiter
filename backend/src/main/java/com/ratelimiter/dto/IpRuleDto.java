package com.ratelimiter.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;
import java.time.LocalDateTime;

public class IpRuleDto {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CreateRequest {
        @NotBlank(message = "IP address is required")
        private String ipAddress;
        @NotBlank(message = "Rule type is required")
        private String ruleType;
        private String reason;
        private LocalDateTime expiresAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class Response {
        private Long id;
        private String ipAddress;
        private String ruleType;
        private String reason;
        private Boolean autoBlocked;
        private LocalDateTime expiresAt;
        private LocalDateTime createdAt;
    }
}
