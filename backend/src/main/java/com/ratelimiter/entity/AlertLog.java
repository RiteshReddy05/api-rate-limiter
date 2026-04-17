package com.ratelimiter.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "alert_logs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AlertLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_type", nullable = false)
    private AlertType alertType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Severity severity;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(name = "api_key_value", length = 64)
    private String apiKeyValue;

    @Column(name = "ip_address", length = 45)
    private String ipAddress;

    @Column(columnDefinition = "JSON")
    private String metadata;

    @Column(nullable = false)
    private Boolean resolved = false;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public enum AlertType {
        RATE_LIMIT_WARNING, HIGH_ERROR_RATE, SUSPECTED_DDOS, AUTO_BLACKLIST
    }

    public enum Severity {
        INFO, WARNING, CRITICAL
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
